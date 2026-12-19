package com.teamwizardry.wizardry.common.module.effects.vanish;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_vanish")
public class ModuleEffectVanish implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_time"};
	}

	@ModuleOverride("shape_zone_run")
	public boolean onRunZone(Level world, SpellData data, SpellRing ring, @ContextRing SpellRing childRing) {
		double aoe = ring.getAttributeValue(world, AttributeRegistry.AREA, data);
		double range = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		Vec3 targetPos = data.getTarget(world);

		if (targetPos == null) return false;

		Vec3 min = targetPos.subtract(aoe, range, aoe);
		Vec3 max = targetPos.add(aoe, range, aoe);

		List<Entity> entities = world.getEntities(null, new AABB(min, max));
		for (Entity entity : entities) {
			if (entity instanceof LivingEntity) {
				if (!VanishTracker.isVanished(entity) && entity.distanceToSqr(targetPos.x, targetPos.y, targetPos.z) <= aoe * aoe) {
					SpellData copy = data.copy();
					copy.processEntity(entity, false);
					run(world, (ModuleInstanceEffect) childRing.getModule(), copy, childRing);
				}
			}
		}
		return true;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);

		double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 20;

		if (targetEntity instanceof LivingEntity) {
			if (!spellRing.taxCaster(world, spell, true)) return false;

			((LivingEntity) targetEntity).level().playSound(null, targetEntity.blockPosition(), ModSounds.ETHEREAL_PASS_BY, SoundSource.NEUTRAL, 0.5f, 1);
			((LivingEntity) targetEntity).addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) duration, 100, false, false));
			((LivingEntity) targetEntity).addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, (int) duration, 100, false, false));
			VanishTracker.vanish(targetEntity, (int) duration);
			//	((LivingEntity) targetEntity).addEffect(new MobEffectInstance(ModPotions.VANISH, (int) duration, 0, true, false));
		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		LibParticles.EFFECT_REGENERATE(world, position, instance.getPrimaryColor());
	}

}

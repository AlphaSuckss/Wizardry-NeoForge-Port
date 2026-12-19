package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.IContinuousModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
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
@RegisterModule(ID="effect_telekinesis")
public class ModuleEffectTelekinesis implements IModuleEffect, IContinuousModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 targetPos = spell.getTarget(world);
		Entity caster = spell.getCaster(world);

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell) * 2;

		if (targetPos == null) return false;

		List<Entity> entityList = world.getEntities(caster, new AABB(BlockPos.containing(targetPos)).inflate(potency, potency, potency));

		if (RandUtil.nextInt(10) == 0)
			world.playSound(null, BlockPos.containing(targetPos), ModSounds.ETHEREAL_PASS_BY, SoundSource.NEUTRAL, 0.5f, RandUtil.nextFloat());
		for (Entity entity : entityList) {
			double dist = entity.position().distanceTo(targetPos);
			if (dist > potency) continue;
			if (!spellRing.taxCaster(world, spell, true)) return false;

			final double upperMag = 1;
			final double scale = 1;
			double mag = upperMag * (scale * dist / (-scale * dist - 1) + 1);

			Vec3 dir = targetPos.subtract(entity.position()).normalize().scale(mag);

			entity.setDeltaMovement((dir.x), entity.getDeltaMovement().y, entity.getDeltaMovement().z);
			entity.setDeltaMovement(entity.getDeltaMovement().x, (dir.y), entity.getDeltaMovement().z);
			entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y, (dir.z));
			entity.fallDistance = 0;
			entity.hurtMarked = true;

			if (entity instanceof LivingEntity) {
				((LivingEntity) entity).addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 2, 1, false, false));
			}

		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(50);
		glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
		glitter.setScale(1);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));

		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 5, 0, (aFloat, particleBuilder) -> {
			glitter.setLifetime(RandUtil.nextInt(10, 20));
			glitter.setScale(RandUtil.nextFloat());
			glitter.setScaleFunction(new InterpScale(1, 0));
			glitter.setAlphaFunction(new InterpFloatInOut(0.3f, RandUtil.nextFloat()));
			glitter.setMotion(new Vec3(
					RandUtil.nextDouble(-0.1, 0.1),
					RandUtil.nextDouble(-0.1, 0.1),
					RandUtil.nextDouble(-0.1, 0.1)
			));
		});
	}
}

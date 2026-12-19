package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.common.core.DamageSourceMana;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpCircle;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@RegisterModule(ID = "effect_sonic")
public class ModuleEffectSonic implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency", "modifier_increase_aoe"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);
		BlockPos pos = spell.getTargetPos();

		if (pos == null) return false;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 2;
		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell) / 2;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity instanceof LivingEntity) {
			world.playSound(null, pos, ModSounds.SOUND_BOMB, SoundSource.NEUTRAL, 1, RandUtil.nextFloat(0.8f, 1.2f));
			damageEntity((LivingEntity) targetEntity, caster, (float) potency);

			if (((LivingEntity) targetEntity).getHealth() <= 0) {
				Vec3 targetPos = targetEntity.position();
				double sqArea = area * area;
				AABB aabb = new AABB(targetEntity.blockPosition()).inflate(area);
				world.getEntitiesOfClass(LivingEntity.class, aabb).stream()
						.filter(entity -> entity != caster && entity != targetEntity && entity.position().distanceToSqr(targetPos) < sqArea)
						.forEach(entity -> damageEntity(entity, caster, (float) potency));
			}
		}
		return true;
	}

	private void damageEntity(LivingEntity target, Entity caster, float damage) {
		Level world = target.level();
		int invTime = target.invulnerableTime;
		target.invulnerableTime = 0;
		if (caster instanceof LivingEntity) ((LivingEntity) caster).setLastHurtMob(target);
		target.hurt(DamageSourceMana.spell(world, caster instanceof Player ? caster : null), damage);
		target.invulnerableTime = invTime;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity target = spell.getVictim(world);
		Vec3 look = spell.getData(SpellData.DefaultKeys.LOOK);

		if (target == null || look == null) return;

		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
		glitter.setRender(Wizardry.location(NBTConstants.MISC.DIAMOND));
		glitter.setDeceleration(new Vec3(0.5, 0.5, 0.5));
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.01, 0.01), 0));

		Vec3 entityOrigin = target.position().add(target.getBbWidth() / 2.0, target.getBbHeight() / 2.0, target.getBbWidth() / 2.0);
		InterpCircle circle = new InterpCircle(Vec3.ZERO, new Vec3(0, 1, 0), target.getBbWidth());

		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell) / 2;
		for (Vec3 origin : circle.list(50)) {
			ParticleSpawner.spawn(glitter, world, new StaticInterp<>(entityOrigin.add(origin)), 5, 0, (aFloat, particleBuilder) -> {
				particleBuilder.setLifetime(RandUtil.nextInt(50, 100));
				particleBuilder.setScale(RandUtil.nextFloat(0.25f, 1));
				particleBuilder.setAlphaFunction(new InterpFloatInOut(0.1f, 0.5f));
				particleBuilder.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.01, 0.01), 0));

				particleBuilder.setMotion(origin.normalize().scale(RandUtil.nextDouble(0, area / 2.0)));

				particleBuilder.setJitter(1, new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01)));
			});
		}
	}
}

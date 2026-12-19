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
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@RegisterModule(ID="effect_shatter")
public class ModuleEffectShatter implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);
		BlockPos pos = spell.getTargetPos();

		if (pos == null) return false;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 2;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity instanceof LivingEntity) {
			
			MobEffectInstance slowness = ((LivingEntity) targetEntity).getEffect(MobEffects.MOVEMENT_SLOWDOWN);
			MobEffectInstance frost = ((LivingEntity) targetEntity).getEffect(ModPotions.SLIPPERY);
			int mult = 0;
			if (slowness != null)
				mult += slowness.getAmplifier() + 1;
			if (frost != null)
				mult += frost.getAmplifier() + 1;
			potency *= 1 + mult * 0.5;
			
			int invTime = targetEntity.invulnerableTime;
			targetEntity.invulnerableTime = 0;

			world.playSound(null, pos, ModSounds.MARBLE_EXPLOSION, SoundSource.NEUTRAL, 2, RandUtil.nextFloat(0.8f, 1.2f));
			world.playSound(null, pos, ModSounds.FIREWORK, SoundSource.NEUTRAL, 2, RandUtil.nextFloat(0.8f, 1.2f));
			if (caster instanceof LivingEntity) ((LivingEntity) caster).setLastHurtMob(targetEntity);
			targetEntity.hurt(DamageSourceMana.spell(world, caster instanceof Player ? caster : null), (float) potency);
			
			targetEntity.invulnerableTime = invTime;
		}

		// TODO: EffectShatter Sound
//		Vec3 target = spell.getTargetWithFallback();
//		if (target != null)
//			world.playSound(null, BlockPos.containing(target), ModSounds.CHAINY_ZAP, SoundSource.NEUTRAL, 0.5f, 1f);
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.disableRandom();
		glitter.setDeceleration(new Vec3(0.5, 0.5, 0.5));

		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 100, 0, (i, builder) -> {
			builder.setLifetime(RandUtil.nextInt(30, 60));
			builder.setScale((float) RandUtil.nextDouble(0.3, 0.5));
			builder.setAlphaFunction(new InterpFloatInOut(0.0f, 0.3f));
			builder.setColor(RandUtil.nextBoolean() ? spellRing.getPrimaryColor() : spellRing.getSecondaryColor());
			builder.setAcceleration(new Vec3(0, 0.001, 0));

			double radius = 1;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			builder.setMotion(new Vec3(x, RandUtil.nextDouble(-radius, radius), z).normalize().scale(RandUtil.nextFloat(2)));

			builder.setTick(particle -> {
				if (particle.getAge() > 15) {

					particle.setAcceleration(new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(0.01, 0.03), RandUtil.nextDouble(-0.01, 0.01)));
										particle.setVelocity(particle.getVelocity().add(new Vec3(RandUtil.nextDouble(-0.05, 0.05), 0, RandUtil.nextDouble(-0.05, 0.05))));
				}
			});
		});
	}
}

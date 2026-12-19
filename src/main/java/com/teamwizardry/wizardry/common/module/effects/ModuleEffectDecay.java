package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@RegisterModule(ID = "effect_decay")
public class ModuleEffectDecay implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency", /*"modifier_increase_aoe", */"modifier_extend_time"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
//		;
		Entity targetEntity = spell.getVictim(world);
		BlockPos targetPos = spell.getTargetPos();
//		Entity caster = spell.getCaster(world);

		if (targetPos == null) return false;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 5;
//		double area = spellRing.getAttributeValue(AttributeRegistry.AREA, spell) / 2;
		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		world.playSound(null, targetPos, ModSounds.SLOW_MOTION_IN, SoundSource.NEUTRAL, 1, RandUtil.nextFloat(0.1f, 0.5f));

		if (targetEntity instanceof LivingEntity) {
			LivingEntity target = (LivingEntity) targetEntity;
			target.addEffect(new MobEffectInstance(MobEffects.WITHER, (int) time, (int) potency));
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) time, (int) potency));
		}

		if (targetPos != null) {
			// TODO: Add block decay
		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.enableMotionCalculation();
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 500, 0, (i, build) -> {
			double radius = 1;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			build.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.1f, 1f), 1f));
			build.setMotion(new Vec3(x, RandUtil.nextDouble(-radius, radius), z).normalize().scale(1.5 * RandUtil.nextFloat()));
			build.setAcceleration(Vec3.ZERO);
			build.setLifetime(50);
			build.setDeceleration(new Vec3(0.7, 0.7, 0.7));
			build.setAlphaFunction(new InterpFloatInOut(0f, 0.1f));

			build.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));

			build.setTick(particle -> {
				if (particle.getAge() > 15) {

					particle.setAcceleration(new Vec3(0, -0.015, 0));
										particle.setVelocity(particle.getVelocity().add(new Vec3(RandUtil.nextDouble(-0.05, 0.05), 0, RandUtil.nextDouble(-0.05, 0.05))));
				}
			});
		});
	}
}

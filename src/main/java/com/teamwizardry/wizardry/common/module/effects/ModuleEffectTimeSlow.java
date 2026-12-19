package com.teamwizardry.wizardry.common.module.effects;

import net.neoforged.neoforge.event.tick.EntityTickEvent;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

import java.util.List;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "effect_time_slow")
public class ModuleEffectTimeSlow implements IModuleEffect, ILingeringModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency", "modifier_extend_time"};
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
				if (!((LivingEntity) entity).hasEffect(ModPotions.TIME_SLOW) && entity.distanceToSqr(targetPos.x, targetPos.y, targetPos.z) <= aoe * aoe) {
					SpellData copy = data.copy();
					copy.processEntity(entity, false);
					runOnStart(world, copy, childRing);
				}
			}
		}
		return true;
	}


	@Override
	@SuppressWarnings("unused")
	public boolean runOnStart(Level world, SpellData spell, SpellRing spellRing) {
		BlockPos targetPos = spell.getTargetPos();
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);

		if (targetEntity instanceof LivingEntity && !((LivingEntity) targetEntity).hasEffect(ModPotions.TIME_SLOW)) {
			double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);
			double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;
			if (!spellRing.taxCaster(world, spell, true)) return false;

			((LivingEntity) targetEntity).addEffect(new MobEffectInstance(ModPotions.TIME_SLOW, (int) duration, (int) potency, false, false));
			((LivingEntity) targetEntity).addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, (int) duration, (int) potency, false, false));
		}
		return true;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity victim = spell.getVictim(world);

		if (victim == null) return;

		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setScaleFunction(new InterpScale(1, 0));
		glitter.setCollision(true);
		glitter.enableMotionCalculation();
		glitter.setAcceleration(new Vec3(0, RandUtil.nextBoolean() ? -0.0001 : 0.0001, 0));
		glitter.disableRandom();

		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(victim.position().add(0, victim.getBbHeight() / 2, 0)), 5, 0, (aFloat, particleBuilder) -> {
			glitter.setLifetime(RandUtil.nextInt(40, 80));
			glitter.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.5f, 1f), 0f));
			glitter.setAlphaFunction(new InterpFloatInOut(0.5f, 0.5f));

			double radius = RandUtil.nextDouble(0, 2);
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			Vec3 dest = new Vec3(x, RandUtil.nextDouble(-radius, radius), z);
			glitter.setPositionOffset(dest);
			glitter.setMotion(new Vec3(RandUtil.nextDouble(-0.001, 0.001), 0, RandUtil.nextDouble(-0.001, 0.001)));

			//glitter.setPositionFunction(new InterpSlowDown(Vec3.ZERO, new Vec3(0, RandUtil.nextDouble(-1, 1), 0)));
			//glitter.setPositionFunction(new InterpBezier3D(Vec3.ZERO, position.subtract(dest), dest.scale(2), new Vec3(position.x, radius, position.z)));
		});
	}

	@Override
	public int getLingeringTime(Level world, SpellData spell, SpellRing spellRing) {
		double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;
		return (int) duration;
	}
}

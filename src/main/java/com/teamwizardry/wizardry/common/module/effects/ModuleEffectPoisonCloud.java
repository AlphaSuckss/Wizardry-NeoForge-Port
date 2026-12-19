package com.teamwizardry.wizardry.common.module.effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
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
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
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

@RegisterModule(ID = "effect_poison_cloud")
public class ModuleEffectPoisonCloud implements IModuleEffect, ILingeringModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_increase_potency", "modifier_extend_time"};
	}

	private static boolean endsSoon(LivingEntity entity, Holder<MobEffect> type, int ticks) {
		MobEffectInstance effect = entity.getEffect(type);
		return effect == null || effect.endsWithin(ticks);
	}

	@Override
	public boolean runOnStart(Level world, SpellData spell, SpellRing spellRing) {
		return spellRing.taxCaster(world, spell, true);
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);
		BlockPos pos = spell.getTargetPos();

		if (position == null || pos == null) return true;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);

		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);

		if (world.getGameTime() % 10 == 0)
			world.playSound(null, pos, ModSounds.FIZZING_LOOP, SoundSource.NEUTRAL, RandUtil.nextFloat(0.6f, 1f), RandUtil.nextFloat(0.1f, 4f));
		for (Entity entity : world.getEntities(null, new AABB(BlockPos.containing(position)).inflate(area, area, area))) {
			if (entity instanceof LivingEntity) {
				LivingEntity living = (LivingEntity) entity;
				// Poison only hurts as it runs down, so it must not start over on every tick.
				if (potency >= 3 && endsSoon(living, MobEffects.CONFUSION, 60)) {
					living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100));
				}
				if (endsSoon(living, MobEffects.POISON, 10)) living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, (int) (potency / 3)));
			}
		}

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(0);
		if (RandUtil.nextInt(5) != 0)
			glitter.setColor(instance.getPrimaryColor());
		else glitter.setColor(instance.getSecondaryColor());
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SMOKE));

		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 20, 0, (aFloat, particleBuilder) -> {
			particleBuilder.setLifetime(RandUtil.nextInt(10, 40));
			particleBuilder.setScale(RandUtil.nextFloat(5, 10));
			particleBuilder.setAlpha(RandUtil.nextFloat(0.3f, 0.5f));
			particleBuilder.setAlphaFunction(new InterpFloatInOut(0.3f, 0.4f));
			double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = area * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			particleBuilder.setPositionOffset(new Vec3(x, RandUtil.nextDouble(-r, r), z));
			particleBuilder.setMotion(new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01)));
			//	particleBuilder.setAcceleration(new Vec3(0, -0.015, 0));
		});
	}

	@Override
	public int getLingeringTime(Level world, SpellData spell, SpellRing spellRing) {
		return (int) (spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10);
	}
}

package com.teamwizardry.wizardry.common.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

/** A spell effect. Milk does not cure these. */
public class PotionBase extends MobEffect {
	public PotionBase(MobEffectCategory category, int color) {
		super(category, color);
	}

	@Override
	public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effect) {
	}

	/** Called when the effect runs out or is taken away. */
	public void onEnd(LivingEntity entity, int amplifier) {
	}
}

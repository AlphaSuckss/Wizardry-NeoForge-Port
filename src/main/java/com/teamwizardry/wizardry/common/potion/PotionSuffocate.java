package com.teamwizardry.wizardry.common.potion;

import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class PotionSuffocate extends PotionBase {
	public PotionSuffocate() {
		super(MobEffectCategory.HARMFUL, 0x00003C);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return duration % 20 == 0;
	}

	@Override
	public boolean applyEffectTick(LivingEntity entity, int amplifier) {
		entity.setAirSupply(0);
		entity.hurt(entity.damageSources().drown(), 2);
		return true;
	}
}

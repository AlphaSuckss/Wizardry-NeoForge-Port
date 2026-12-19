package com.teamwizardry.wizardry.common.entity.ai;

import net.minecraft.world.entity.EntitySelector;
import com.teamwizardry.wizardry.common.entity.EntityUnicorn;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** The unicorn gets ready for two seconds and then runs into its target. */
public class EntityAIUnicornCharge extends Goal {
	private final EntityUnicorn unicorn;
	private final float speed;
	private final float maxRange;
	private final double damage;
	private boolean targetHit = false;

	public EntityAIUnicornCharge(EntityUnicorn unicorn, float speed, float maxRange, double damage) {
		this.unicorn = unicorn;
		this.speed = speed;
		this.maxRange = maxRange;
		this.damage = damage;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public boolean canUse() {
		LivingEntity target = unicorn.getTarget();
		return target != null && target.isAlive() && target.distanceTo(unicorn) <= maxRange;
	}

	@Override
	public void start() {
		unicorn.isCharging = true;
		unicorn.prepareChargeTicks = 0;
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity target = unicorn.getTarget();
		if (target == null || !target.isAlive() || unicorn.distanceTo(target) >= maxRange * 1.5) return false;
		return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target) && !targetHit;
	}

	@Override
	public void tick() {
		LivingEntity target = unicorn.getTarget();
		if (unicorn.isRemoved() || target == null) return;
		if (unicorn.prepareChargeTicks < 40) {
			unicorn.prepareChargeTicks++;
			return;
		}
		unicorn.getNavigation().moveTo(target, speed);
		if (!unicorn.getBoundingBox().inflate(1).intersects(target.getBoundingBox())) return;

		float sin = Mth.sin(unicorn.getYRot() * Mth.DEG_TO_RAD);
		float cos = Mth.cos(unicorn.getYRot() * Mth.DEG_TO_RAD);
		target.hurt(unicorn.damageSources().mobAttack(unicorn), (float) damage);
		target.knockback(3, sin, -cos);
		unicorn.knockback(0.5, -sin, cos);
		int invulnerable = target.invulnerableTime;
		target.invulnerableTime = 0;
		target.hurt(unicorn.damageSources().magic(), (float) damage * 0.2f);
		target.invulnerableTime = invulnerable;
		targetHit = true;
	}

	@Override
	public void stop() {
		unicorn.getNavigation().stop();
		unicorn.isCharging = false;
		unicorn.prepareChargeTicks = 0;
		targetHit = false;
	}
}

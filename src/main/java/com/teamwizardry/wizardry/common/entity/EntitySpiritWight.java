package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

public class EntitySpiritWight extends EntitySpirit {
	public EntitySpiritWight(EntityType<? extends EntitySpiritWight> type, Level level) {
		super(type, level, 0.1);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 100).add(Attributes.MAX_HEALTH, 20);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 50));
	}

	@Override
	protected void doPush(Entity entity) {
		if (getHealth() > 0 && entity instanceof LivingEntity living) {
			if (entity instanceof EntitySpiritWight) {
				living.setDeltaMovement(living.getDeltaMovement().add(RandUtil.nextDouble(-0.4, 0.4), RandUtil.nextDouble(-0.4, 0.4), RandUtil.nextDouble(-0.4, 0.4)));
				return;
			}
			living.setDeltaMovement(living.getDeltaMovement().add(0, 0.4, 0));
			living.setLastHurtByMob(this);
		}
		entity.fallDistance = 0;
		PosUtils.allowFloating(entity);
		if (level().isClientSide) {
			Vec3 normal = new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(0.1, 0.4), RandUtil.nextDouble(-0.01, 0.01));
			LibParticles.AIR_THROTTLE(level(), getEyePosition(), normal, Color.WHITE, Color.YELLOW, RandUtil.nextDouble(0.2, 1));
		}
	}

	@Override
	protected void tickParticles(boolean angry, boolean playerNear) {
		if (angry) LibParticles.SPIRIT_WIGHT_FLAME_CLOSE(level(), getEyePosition());
		else if (playerNear) LibParticles.SPIRIT_WIGHT_FLAME_FAR(level(), getEyePosition());
		else LibParticles.SPIRIT_WIGHT_FLAME_NORMAL(level(), getEyePosition());
	}

	@Override
	protected Color getParticleColor() {
		return Color.YELLOW;
	}
}

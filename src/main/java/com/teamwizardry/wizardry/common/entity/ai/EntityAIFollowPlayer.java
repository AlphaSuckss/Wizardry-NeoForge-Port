package com.teamwizardry.wizardry.common.entity.ai;

import com.teamwizardry.wizardry.common.entity.EntityBackupZombie;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/** Follows the caster that called this zombie, and catches up by teleporting. */
public class EntityAIFollowPlayer extends Goal {
	private final EntityBackupZombie zombie;
	private final double speed;
	private final float minDist;
	private final float maxDist;
	@Nullable
	private LivingEntity owner;
	private int timeToRecalcPath;

	public EntityAIFollowPlayer(EntityBackupZombie zombie, double speed, float minDist, float maxDist) {
		this.zombie = zombie;
		this.speed = speed;
		this.minDist = minDist;
		this.maxDist = maxDist;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		owner = zombie.getOwner() == null ? null : zombie.level().getPlayerByUUID(zombie.getOwner());
		return owner != null && !owner.isSpectator() && zombie.distanceTo(owner) >= minDist;
	}

	@Override
	public boolean canContinueToUse() {
		return !zombie.getNavigation().isDone() && owner != null && zombie.distanceTo(owner) > maxDist;
	}

	@Override
	public void start() {
		timeToRecalcPath = 0;
	}

	@Override
	public void stop() {
		owner = null;
		zombie.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (owner == null) return;
		zombie.getLookControl().setLookAt(owner, 10, zombie.getMaxHeadXRot());
		if (--timeToRecalcPath > 0) return;
		timeToRecalcPath = adjustedTickDelay(10);
		if (zombie.getNavigation().moveTo(owner, speed) || zombie.isLeashed() || zombie.distanceTo(owner) < 12) return;
		BlockPos corner = owner.blockPosition().offset(-2, 0, -2);
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(4, 0, 4))) {
			if (Math.abs(pos.getX() - owner.getBlockX()) < 2 && Math.abs(pos.getZ() - owner.getBlockZ()) < 2) continue;
			Level level = zombie.level();
			if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !level.noCollision(zombie, zombie.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos)))) continue;
			zombie.moveTo(pos, zombie.getYRot(), zombie.getXRot());
			zombie.getNavigation().stop();
			return;
		}
	}
}

package com.teamwizardry.wizardry.api.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public final class PosUtils {
	public static final List<Direction> symmetricFacingValues = List.of(Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);

	private PosUtils() {
	}

	/** Call this while magic holds something up, or servers kick the player for flying. */
	public static void allowFloating(Entity entity) {
		if (entity instanceof ServerPlayer player && player.connection != null) player.connection.aboveGroundTickCount = 0;
	}

	public static Direction[] getPerpendicularFacings(Direction facing) {
		return switch (facing.getAxis()) {
			case Y -> new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
			case Z -> new Direction[]{Direction.UP, Direction.DOWN, Direction.WEST, Direction.EAST};
			case X -> new Direction[]{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH};
		};
	}

	/** Finds a block at a place, beside it, or just below one of those. */
	@Nullable
	public static BlockPos checkNeighborBlocksThoroughly(Level world, BlockPos origin, Block block) {
		if (world.getBlockState(origin).is(block)) return origin;
		for (Direction facing : Direction.values()) {
			BlockPos pos = origin.relative(facing);
			if (world.getBlockState(pos).is(block)) return pos;
			if (world.getBlockState(pos.below()).is(block)) return pos.below();
		}
		return null;
	}

	public static Vec3 vecFromRotations(float pitch, float yaw) {
		return Vec3.directionFromRotation(pitch, yaw);
	}

	/** Throws everything within 32 blocks away from a place, or pulls it in. */
	public static void boom(Level world, Vec3 pos, @Nullable Entity excluded, double scale, boolean pull) {
		for (Entity entity : world.getEntities(excluded, AABB.ofSize(pos, 65, 65, 65))) {
			double distance = entity.position().distanceTo(pos) / 32;
			// The corners of the box are further away.
			if (distance > 1 || entity.isSpectator()) continue;
			double strength = pull ? distance : 1 - distance;
			entity.setDeltaMovement(entity.getDeltaMovement().add(entity.position().subtract(pos).normalize().scale((pull ? -1 : 1) * strength * scale)));
			entity.fallDistance = 0;
			entity.hurtMarked = true;
		}
	}
}

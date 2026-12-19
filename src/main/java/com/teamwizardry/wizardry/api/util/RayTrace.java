package com.teamwizardry.wizardry.api.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/** Looks along a line for the first block or entity. */
public class RayTrace {
	private final Level world;
	private final Vec3 slope;
	private final Vec3 origin;
	private final double range;
	private boolean skipBlocks;
	private boolean skipEntities;
	private boolean returnLastUncollidableBlock = true;
	private boolean ignoreBlocksWithoutBoundingBoxes;
	private Predicate<Entity> entityFilter = entity -> true;
	private Predicate<Block> blockFilter = block -> true;

	public RayTrace(Level world, Vec3 slope, Vec3 origin, double range) {
		this.world = world;
		this.slope = slope;
		this.origin = origin;
		this.range = range;
	}

	public RayTrace setEntityFilter(Predicate<Entity> filter) {
		entityFilter = filter;
		return this;
	}

	public RayTrace setBlockFilter(Predicate<Block> filter) {
		blockFilter = filter;
		return this;
	}

	/** Whether hitting nothing gives a miss. Otherwise it gives the block at the end of the line. */
	public RayTrace setReturnLastUncollidableBlock(boolean returnLastUncollidableBlock) {
		this.returnLastUncollidableBlock = returnLastUncollidableBlock;
		return this;
	}

	public RayTrace setIgnoreBlocksWithoutBoundingBoxes(boolean ignoreBlocksWithoutBoundingBoxes) {
		this.ignoreBlocksWithoutBoundingBoxes = ignoreBlocksWithoutBoundingBoxes;
		return this;
	}

	public RayTrace setSkipEntities(boolean skipEntities) {
		this.skipEntities = skipEntities;
		return this;
	}

	public RayTrace setSkipBlocks(boolean skipBlocks) {
		this.skipBlocks = skipBlocks;
		return this;
	}

	public HitResult trace() {
		Vec3 end = origin.add(slope.normalize().scale(range));
		HitResult block = skipBlocks ? null : traceBlock(end);
		if (block == null) {
			Direction side = Direction.getNearest(slope.x, slope.y, slope.z).getOpposite();
			block = returnLastUncollidableBlock && !skipBlocks ? BlockHitResult.miss(end, side, BlockPos.containing(end)) : new BlockHitResult(end, side, BlockPos.containing(end), false);
		}
		HitResult entity = skipEntities ? null : traceEntity(end);
		return entity != null && origin.distanceToSqr(entity.getLocation()) < origin.distanceToSqr(block.getLocation()) ? entity : block;
	}

	@Nullable
	private HitResult traceEntity(Vec3 end) {
		HitResult closest = null;
		for (Entity entity : world.getEntities((Entity) null, new AABB(origin, end).inflate(1), entityFilter)) {
			AABB box = entity.getBoundingBox();
			Vec3 hit = box.contains(origin) ? origin : box.clip(origin, end).orElse(null);
			if (hit != null && (closest == null || origin.distanceToSqr(hit) < origin.distanceToSqr(closest.getLocation()))) closest = new EntityHitResult(entity, hit);
		}
		return closest;
	}

	@Nullable
	private HitResult traceBlock(Vec3 end) {
		// The block that the line starts in is never hit. It can be a plant in front of the eyes, or the block that a chained spell just hit.
		BlockPos start = BlockPos.containing(origin);
		return BlockGetter.traverseBlocks(origin, end, this, (trace, pos) -> {
			if (pos.equals(start)) return null;
			BlockState state = world.getBlockState(pos);
			if (state.isAir() || state.getBlock() instanceof LiquidBlock || !blockFilter.test(state.getBlock())) return null;
			if (ignoreBlocksWithoutBoundingBoxes && !state.is(BlockTags.PORTALS) && state.getCollisionShape(world, pos).isEmpty()) return null;
			return state.getShape(world, pos).clip(origin, end, pos);
		}, trace -> null);
	}

	/** How far a spell caster can reach. */
	public static double reach(@Nullable Entity caster) {
		return caster instanceof Player player ? player.blockInteractionRange() : 5;
	}
}

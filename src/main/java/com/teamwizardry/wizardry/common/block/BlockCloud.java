package com.teamwizardry.wizardry.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.property.Properties;

public class BlockCloud extends Block {
	public static final BooleanProperty HAS_LIGHT_VALUE = BooleanProperty.create("has_light_value");

	public BlockCloud(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HAS_LIGHT_VALUE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HAS_LIGHT_VALUE);
	}

	@Override
	protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
		return neighbour.is(this) || super.skipRendering(state, neighbour, side);
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state, BlockGetter world, BlockPos pos) {
		return true;
	}

	@Override
	protected int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
		return 0;
	}

	@Override
	protected float getShadeBrightness(BlockState state, BlockGetter world, BlockPos pos) {
		return 1;
	}

	/** Landing on a cloud never hurts. */
	@Override
	public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
	}

	@Override
	public boolean addLandingEffects(BlockState state, ServerLevel world, BlockPos pos, BlockState other, LivingEntity entity, int particles) {
		return true;
	}

	@Override
	public void updateEntityAfterFallOn(BlockGetter world, Entity entity) {
		Vec3 motion = entity.getDeltaMovement();
		double bounce = motion.y < -0.5 ? -motion.y * (entity instanceof LivingEntity ? 0.625 : 0.5) : 0;
		entity.setDeltaMovement(motion.x, bounce, motion.z);
	}
}

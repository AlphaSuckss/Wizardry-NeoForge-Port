package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.client.gui.GuiHandler;
import com.teamwizardry.wizardry.common.tile.TileMagiciansWorktable;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;

/** A table two blocks wide. */
public class BlockMagiciansWorktable extends BlockModContainer {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty ISLEFTSIDE = BooleanProperty.create("is_left_side");

	public BlockMagiciansWorktable(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ISLEFTSIDE, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ISLEFTSIDE);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		for (boolean left : new boolean[]{true, false}) {
			BlockState part = state.setValue(ISLEFTSIDE, left);
			BlockPos other = otherPart(part, context.getClickedPos());
			if (context.getLevel().getWorldBorder().isWithinBounds(other) && context.getLevel().getBlockState(other).canBeReplaced()) return part;
		}
		return null;
	}

	@Override
	public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		if (world.isClientSide) return;
		BlockPos other = otherPart(state, pos);
		world.setBlockAndUpdate(other, state.setValue(ISLEFTSIDE, !state.getValue(ISLEFTSIDE)));
		link(world, pos, other);
		link(world, other, pos);
	}

	private static void link(Level world, BlockPos pos, BlockPos other) {
		if (world.getBlockEntity(pos) instanceof TileMagiciansWorktable table) {
			table.linkedTable = other;
			table.setChanged();
		}
	}

	@Override
	protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moved) {
		super.onRemove(state, world, pos, newState, moved);
		BlockPos other = otherPart(state, pos);
		if (!newState.is(this) && world.getBlockState(other).is(this)) world.removeBlock(other, false);
	}

	private static BlockPos otherPart(BlockState part, BlockPos pos) {
		Direction facing = part.getValue(FACING);
		return pos.relative(part.getValue(ISLEFTSIDE) ? facing.getCounterClockWise() : facing.getClockWise());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
		if (world.isClientSide) GuiHandler.openWorktable(pos);
		return InteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileMagiciansWorktable(pos, state);
	}
}

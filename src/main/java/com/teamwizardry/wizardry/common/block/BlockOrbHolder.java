package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.common.tile.TileOrbHolder;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class BlockOrbHolder extends BlockModContainer {
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

	public BlockOrbHolder(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileOrbHolder(pos, state);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(world.getBlockEntity(pos) instanceof TileOrbHolder tile)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!tile.containsCell()) {
			if (!held.is(ModItems.ORB) && !held.is(ModItems.PEARL_NACRE)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (!world.isClientSide) tile.setItemStack(held.split(1));
		} else if (!world.isClientSide) {
			ItemStack stack = tile.getItemStack().copy();
			tile.setItemStack(ItemStack.EMPTY);
			ItemHandlerHelper.giveItemToPlayer(player, stack);
		}
		tile.setChanged();
		return ItemInteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}

package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.api.structure.WizardryStructure;
import com.teamwizardry.wizardry.common.tile.TileHaloInfuser;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.property.Properties;

/** The altars of sacrament and confession: holds a halo while it is infused. */
public class BlockHaloAltar extends BlockModContainer implements IStructure {
	public BlockHaloAltar(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileHaloInfuser(pos, state);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(world.getBlockEntity(pos) instanceof TileHaloInfuser infuser)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!infuser.getHalo().isEmpty()) {
			if (!held.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (!world.isClientSide) player.setItemInHand(hand, infuser.extractHalo());
		} else if (held.is(ModItems.FAKE_HALO)) {
			if (!world.isClientSide) infuser.setHalo(held.split(1));
		} else return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		return ItemInteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return BlockCraftingPlate.SHAPE;
	}

	@Override
	public WizardryStructure getStructure() {
		return ModStructures.structureManager.getStructure(ModStructures.CRAFTING_PLATE);
	}
}

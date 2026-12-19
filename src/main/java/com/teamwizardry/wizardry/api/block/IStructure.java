package com.teamwizardry.wizardry.api.block;

import net.minecraft.world.level.block.state.properties.Property;
import com.teamwizardry.wizardry.api.structure.WizardryStructure;
import com.teamwizardry.wizardry.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.Set;

public interface IStructure {
	WizardryStructure getStructure();

	private static boolean matches(BlockState wanted, BlockState found) {
		if (wanted == found) return true;
		if (wanted.getBlock() != found.getBlock()) return wanted.is(ModBlocks.MANA_BATTERY) && found.is(ModBlocks.CREATIVE_MANA_BATTERY);
		for (Property<?> property : wanted.getProperties())
			if (property != BlockStateProperties.WATERLOGGED && !wanted.getValue(property).equals(found.getValue(property))) return false;
		return true;
	}

	/** Like {@link #testStructure}, but stops at the first wrong block. */
	default boolean isComplete(Level world, BlockPos pos) {
		BlockPos.MutableBlockPos realPos = new BlockPos.MutableBlockPos();
		for (WizardryStructure.Part part : getStructure().getParts()) {
			BlockState found = world.getBlockState(realPos.setWithOffset(pos, part.pos()));
			if (matches(part.state(), found)) continue;
			return found.getBlock() instanceof StairBlock && found.is(part.state().getBlock()) && testStructure(world, pos).isEmpty();
		}
		return true;
	}

	/** Where the blocks around a position are wrong. Stairs that only face the wrong way are turned. */
	default Set<BlockPos> testStructure(Level world, BlockPos pos) {
		Set<BlockPos> errors = new HashSet<>();
		for (WizardryStructure.Part part : getStructure().getParts()) {
			BlockPos realPos = pos.offset(part.pos());
			BlockState wanted = part.state();
			BlockState found = world.getBlockState(realPos);
			if (matches(wanted, found)) continue;
			if (wanted.getBlock() instanceof StairBlock && found.is(wanted.getBlock()) && wanted.getValue(StairBlock.HALF) == found.getValue(StairBlock.HALF)) {
				if (!world.isClientSide) world.setBlock(realPos, wanted.setValue(StairBlock.WATERLOGGED, found.getValue(StairBlock.WATERLOGGED)), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				continue;
			}
			errors.add(realPos);
		}
		return errors;
	}

	default void buildStructure(Level world, BlockPos pos) {
		if (world.isClientSide) return;
		for (WizardryStructure.Part part : getStructure().getParts()) {
			BlockPos realPos = pos.offset(part.pos());
			if (!matches(part.state(), world.getBlockState(realPos))) world.setBlock(realPos, part.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}
}

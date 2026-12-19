package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.api.structure.WizardryStructure;
import com.teamwizardry.wizardry.common.tile.TileManaBattery;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.property.Properties;

public class BlockManaBattery extends BlockModContainer implements IStructure {
	public BlockManaBattery(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileManaBattery(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
		if (world.isClientSide) return InteractionResult.SUCCESS;
		if (player.isCreative() && player.isShiftKeyDown()) {
			buildStructure(world, pos);
		} else if (world.getBlockEntity(pos) instanceof TileManaBattery tile) {
			tile.revealStructure = !tile.revealStructure;
			tile.markDirty();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public WizardryStructure getStructure() {
		return ModStructures.structureManager.getStructure(ModStructures.MANA_BATTERY);
	}
}

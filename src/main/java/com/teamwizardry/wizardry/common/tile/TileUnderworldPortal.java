package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.init.ModTiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TileUnderworldPortal extends TheEndPortalBlockEntity {
	public TileUnderworldPortal(BlockPos pos, BlockState state) {
		super(ModTiles.UNDERWORLD_PORTAL, pos, state);
	}

	@Override
	public boolean shouldRenderFace(Direction face) {
		return true;
	}
}

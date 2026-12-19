package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.block.TileCachable;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class TileManaMagnet extends TileCachable {
	@Save
	public ItemStack manaOrb = ItemStack.EMPTY;

	public TileManaMagnet(BlockPos pos, BlockState state) {
		super(ModTiles.MANA_MAGNET, pos, state);
	}
}

package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class TileJar extends TileMod {
	@Save
	@Nullable
	public FairyData fairy;

	public TileJar(BlockPos pos, BlockState state) {
		super(ModTiles.JAR, pos, state);
	}
}

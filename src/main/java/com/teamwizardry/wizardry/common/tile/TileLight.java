package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class TileLight extends TileMod {
	/** The module that made this light, which gives it its colour. */
	@Save
	private String moduleId = "";

	public TileLight(BlockPos pos, BlockState state) {
		super(ModTiles.LIGHT, pos, state);
	}

	public void setModule(ModuleInstance module) {
		moduleId = module.getNBTKey();
		markDirty();
	}

	@Nullable
	public ModuleInstance getModule() {
		return moduleId.isEmpty() ? null : ModuleRegistry.INSTANCE.getModule(moduleId);
	}
}

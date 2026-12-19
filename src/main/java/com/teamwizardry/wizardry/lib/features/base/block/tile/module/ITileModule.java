package com.teamwizardry.wizardry.lib.features.base.block.tile.module;

import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** A part of a block entity that saves itself. */
public interface ITileModule {
	CompoundTag write(HolderLookup.Provider registries);

	void read(CompoundTag tag, HolderLookup.Provider registries);

	default void onBreak(TileMod tile) {
	}

	default boolean hasComparatorOutput() {
		return false;
	}

	default float getComparatorOutput(TileMod tile) {
		return 0;
	}
}

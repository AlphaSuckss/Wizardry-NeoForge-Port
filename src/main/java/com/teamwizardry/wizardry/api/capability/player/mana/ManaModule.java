package com.teamwizardry.wizardry.api.capability.player.mana;

import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import com.teamwizardry.wizardry.lib.features.base.block.tile.module.ITileModule;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

public class ManaModule implements ITileModule {
	private final CustomManaCapability handler;

	public ManaModule(CustomManaCapability handler) {
		this.handler = handler;
	}

	public CustomManaCapability getHandler() {
		return handler;
	}

	@Override
	public CompoundTag write(HolderLookup.Provider registries) {
		return handler.serializeNBT();
	}

	@Override
	public void read(CompoundTag tag, HolderLookup.Provider registries) {
		handler.deserializeNBT(tag);
	}

	@Override
	public boolean hasComparatorOutput() {
		return true;
	}

	@Override
	public float getComparatorOutput(TileMod tile) {
		return handler.getMaxMana() <= 0 ? 0 : (float) (handler.getMana() / handler.getMaxMana());
	}
}

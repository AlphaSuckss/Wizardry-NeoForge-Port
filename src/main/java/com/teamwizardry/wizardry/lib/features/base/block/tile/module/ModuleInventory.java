package com.teamwizardry.wizardry.lib.features.base.block.tile.module;

import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ModuleInventory implements ITileModule {
	private final ItemStackHandler handler;

	public ModuleInventory(int size) {
		this(new ItemStackHandler(size));
	}

	public ModuleInventory(ItemStackHandler handler) {
		this.handler = handler;
	}

	public ItemStackHandler getHandler() {
		return handler;
	}

	@Override
	public CompoundTag write(HolderLookup.Provider registries) {
		return handler.serializeNBT(registries);
	}

	@Override
	public void read(CompoundTag tag, HolderLookup.Provider registries) {
		handler.deserializeNBT(registries, tag);
	}

	@Override
	public void onBreak(TileMod tile) {
		for (int i = 0; i < handler.getSlots(); i++)
			Containers.dropItemStack(tile.getWorld(), tile.getPos().getX(), tile.getPos().getY(), tile.getPos().getZ(), handler.getStackInSlot(i));
	}

	@Override
	public boolean hasComparatorOutput() {
		return true;
	}

	@Override
	public float getComparatorOutput(TileMod tile) {
		return ItemHandlerHelper.calcRedstoneFromInventory(handler) / 15f;
	}
}

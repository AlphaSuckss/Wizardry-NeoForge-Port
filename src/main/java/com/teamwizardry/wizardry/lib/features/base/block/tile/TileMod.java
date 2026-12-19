package com.teamwizardry.wizardry.lib.features.base.block.tile;

import com.teamwizardry.wizardry.lib.features.base.block.tile.module.ITileModule;
import com.teamwizardry.wizardry.lib.features.saving.AbstractSaveHandler;
import com.teamwizardry.wizardry.lib.features.saving.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

/** Block entity that saves and syncs its {@code @Save} fields and {@code @Module}s. */
public abstract class TileMod extends BlockEntity {
	private Map<String, ITileModule> modules;

	protected TileMod(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public final BlockPos getPos() {
		return worldPosition;
	}

	public final Level getWorld() {
		return level;
	}

	public final Block getBlockType() {
		return getBlockState().getBlock();
	}

	private Map<String, ITileModule> modules() {
		if (modules == null) {
			modules = new LinkedHashMap<>();
			for (Class<?> c = getClass(); c != TileMod.class; c = c.getSuperclass())
				for (Field field : c.getDeclaredFields())
					if (field.isAnnotationPresent(Module.class)) {
						field.setAccessible(true);
						try {
							modules.put(field.getName(), (ITileModule) field.get(this));
						} catch (IllegalAccessException e) {
							throw new IllegalStateException(e);
						}
					}
		}
		return modules;
	}

	/** Saves the chunk and sends this block entity to nearby players. */
	public void markDirty() {
		if (level == null) return;
		setChanged();
		if (!level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	public void onBreak() {
		modules().values().forEach(module -> module.onBreak(this));
	}

	public int getComparatorOutput() {
		float total = 0;
		int count = 0;
		for (ITileModule module : modules().values())
			if (module.hasComparatorOutput()) {
				total += module.getComparatorOutput(this);
				count++;
			}
		float average = count == 0 ? 0 : total / count;
		return average > 0 ? Math.min(15, (int) (average * 15) + 1) : 0;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("auto", AbstractSaveHandler.writeAutoNBT(this, false));
		CompoundTag parts = new CompoundTag();
		modules().forEach((name, module) -> parts.put(name, module.write(registries)));
		tag.put("module", parts);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		AbstractSaveHandler.readAutoNBT(this, tag.get("auto"), level != null && level.isClientSide);
		CompoundTag parts = tag.getCompound("module");
		modules().forEach((name, module) -> {
			if (parts.contains(name)) module.read(parts.getCompound(name), registries);
		});
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}

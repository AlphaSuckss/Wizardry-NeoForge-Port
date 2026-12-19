package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItem;
import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItemRegistry;
import com.teamwizardry.wizardry.common.entity.EntityHaloInfusionItem;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.ITickable;
import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import com.teamwizardry.wizardry.lib.features.base.block.tile.module.ModuleInventory;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.saving.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class TileHaloInfuser extends TileMod implements ITickable {
	@Module
	private final ModuleInventory haloInv = new ModuleInventory(1);
	/** The slots floating around the altar. They only exist on the server and are made again when the altar loads. */
	private final List<EntityHaloInfusionItem> entities = new ArrayList<>();

	public TileHaloInfuser(BlockPos pos, BlockState state) {
		super(ModTiles.HALO_INFUSER, pos, state);
	}

	@Override
	public void update() {
		if (level.isClientSide) return;
		entities.removeIf(Entity::isRemoved);
		if (entities.size() != HaloInfusionItemRegistry.getItems().size()) {
			refreshEntities();
			updateItems();
		}
	}

	public ItemStack getHalo() {
		return haloInv.getHandler().getStackInSlot(0);
	}

	public void setHalo(ItemStack stack) {
		haloInv.getHandler().setStackInSlot(0, stack);
		updateItems();
		markDirty();
	}

	public ItemStack extractHalo() {
		ItemStack halo = haloInv.getHandler().extractItem(0, 1, false);
		updateItems();
		markDirty();
		return halo;
	}

	private void refreshEntities() {
		entities.forEach(Entity::discard);
		entities.clear();
		int count = HaloInfusionItemRegistry.getItems().size();
		double radius = 3;
		for (int i = 0; i < count; i++) {
			float angle = (float) (i * Math.PI * 2.0 / count);
			EntityHaloInfusionItem entity = new EntityHaloInfusionItem(level, worldPosition, i);
			entity.setPos(worldPosition.getX() + 0.5 + Mth.cos(angle) * radius, worldPosition.getY() + 2, worldPosition.getZ() + 0.5 + Mth.sin(angle) * radius);
			level.addFreshEntity(entity);
			entities.add(entity);
		}
	}

	/** The infusion in each slot, by name. */
	private ListTag slots() {
		ListTag slots = NBTHelper.getList(getHalo(), "slots", Tag.TAG_STRING);
		if (slots == null) slots = new ListTag();
		while (slots.size() < HaloInfusionItemRegistry.getItems().size()) slots.add(StringTag.valueOf(HaloInfusionItemRegistry.EMPTY.getNbtName()));
		return slots;
	}

	private void updateItems() {
		ListTag slots = slots();
		for (EntityHaloInfusionItem entity : entities) entity.setHaloInfusionItem(HaloInfusionItemRegistry.getItemFromName(slots.getString(entity.getSlot())));
	}

	public void setSlot(int slot, HaloInfusionItem item) {
		if (getHalo().isEmpty()) return;
		ListTag slots = slots();
		slots.set(slot, StringTag.valueOf(item.getNbtName()));
		NBTHelper.setList(getHalo(), "slots", slots);
		updateItems();
		markDirty();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		entities.forEach(Entity::discard);
		entities.clear();
	}
}

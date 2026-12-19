package com.teamwizardry.wizardry.api.capability.item;

import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.helpers.RegistryHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** An inventory kept in the custom data of an item stack. */
public class ProxiedItemStackHandler implements IItemHandlerModifiable {
	protected final ItemStack stack;
	protected final String key;
	protected final int size;

	public ProxiedItemStackHandler(ItemStack stack, int size) {
		this(stack, "Inventory", size);
	}

	public ProxiedItemStackHandler(ItemStack stack, String key, int size) {
		this.stack = stack;
		this.key = key;
		this.size = size;
	}

	private ListTag list() {
		ListTag list = NBTHelper.getList(stack, key, Tag.TAG_COMPOUND);
		if (list == null) list = new ListTag();
		while (list.size() < size) list.add(new CompoundTag());
		return list;
	}

	private void writeStack(int index, ItemStack content) {
		ListTag list = list();
		list.set(index, RegistryHelper.writeStack(content));
		NBTHelper.setList(stack, key, list);
		onContentsChanged(index);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack content) {
		validateSlotIndex(slot);
		writeStack(slot, content);
	}

	@Override
	public int getSlots() {
		return size;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		validateSlotIndex(slot);
		// This only looks, so it does not need a copy of everything.
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? ItemStack.EMPTY : RegistryHelper.readStack(data.getUnsafe().getList(key, Tag.TAG_COMPOUND).getCompound(slot));
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack content, boolean simulate) {
		if (content.isEmpty()) return ItemStack.EMPTY;
		ItemStack existing = getStackInSlot(slot);
		if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(content, existing)) return content;
		int limit = Math.min(getSlotLimit(slot), content.getMaxStackSize()) - existing.getCount();
		if (limit <= 0) return content;
		int moved = Math.min(limit, content.getCount());
		if (!simulate) writeStack(slot, content.copyWithCount(existing.getCount() + moved));
		return content.copyWithCount(content.getCount() - moved);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount == 0) return ItemStack.EMPTY;
		ItemStack existing = getStackInSlot(slot);
		if (existing.isEmpty()) return ItemStack.EMPTY;
		ItemStack taken = existing.split(Math.min(amount, existing.getMaxStackSize()));
		if (!simulate) writeStack(slot, existing);
		return taken;
	}

	@Override
	public int getSlotLimit(int slot) {
		return 64;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack content) {
		return true;
	}

	protected void validateSlotIndex(int slot) {
		if (slot < 0 || slot >= size) throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + size + ")");
	}

	protected void onContentsChanged(int slot) {
	}
}

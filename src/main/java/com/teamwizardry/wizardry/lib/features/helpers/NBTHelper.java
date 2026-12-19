package com.teamwizardry.wizardry.lib.features.helpers;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Null-safe NBT access for compounds and for the custom data of item stacks.
 * Reading a stack's compound or list gives a copy; write it back with the matching setter.
 */
public final class NBTHelper {
	private NBTHelper() {
	}

	// Item stacks

	@Nullable
	public static CompoundTag getNBT(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? null : data.copyTag();
	}

	public static void setNBT(ItemStack stack, @Nullable CompoundTag tag) {
		if (stack.isEmpty()) return;
		if (tag == null || tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
		else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	public static boolean hasNBT(ItemStack stack) {
		return stack.has(DataComponents.CUSTOM_DATA);
	}

	@SuppressWarnings("deprecation")
	@Nullable
	private static CompoundTag view(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? null : data.getUnsafe();
	}

	private static void edit(ItemStack stack, Consumer<CompoundTag> change) {
		if (stack.isEmpty()) return;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
	}

	public static boolean hasNBTEntry(ItemStack stack, String key) {
		return hasKey(view(stack), key);
	}

	public static void removeNBTEntry(ItemStack stack, String key) {
		if (hasNBTEntry(stack, key)) edit(stack, tag -> tag.remove(key));
	}

	public static void setBoolean(ItemStack stack, String key, boolean value) {
		edit(stack, tag -> tag.putBoolean(key, value));
	}

	public static void setInt(ItemStack stack, String key, int value) {
		edit(stack, tag -> tag.putInt(key, value));
	}

	public static void setLong(ItemStack stack, String key, long value) {
		edit(stack, tag -> tag.putLong(key, value));
	}

	public static void setFloat(ItemStack stack, String key, float value) {
		edit(stack, tag -> tag.putFloat(key, value));
	}

	public static void setDouble(ItemStack stack, String key, double value) {
		edit(stack, tag -> tag.putDouble(key, value));
	}

	public static void setString(ItemStack stack, String key, String value) {
		edit(stack, tag -> tag.putString(key, value));
	}

	public static void setUUID(ItemStack stack, String key, UUID value) {
		edit(stack, tag -> tag.putUUID(key, value));
	}

	public static void setCompound(ItemStack stack, String key, CompoundTag value) {
		setTag(stack, key, value);
	}

	public static void setList(ItemStack stack, String key, ListTag value) {
		setTag(stack, key, value);
	}

	public static void setTag(ItemStack stack, String key, Tag value) {
		edit(stack, tag -> tag.put(key, value.copy()));
	}

	public static boolean getBoolean(ItemStack stack, String key, boolean fallback) {
		return getBoolean(view(stack), key, fallback);
	}

	public static int getInt(ItemStack stack, String key, int fallback) {
		return getInteger(view(stack), key, fallback);
	}

	public static long getLong(ItemStack stack, String key, long fallback) {
		return getLong(view(stack), key, fallback);
	}

	public static float getFloat(ItemStack stack, String key, float fallback) {
		return getFloat(view(stack), key, fallback);
	}

	public static double getDouble(ItemStack stack, String key, double fallback) {
		return getDouble(view(stack), key, fallback);
	}

	@Nullable
	public static String getString(ItemStack stack, String key) {
		return getString(view(stack), key);
	}

	@Nullable
	public static CompoundTag getCompound(ItemStack stack, String key) {
		CompoundTag tag = getCompoundTag(view(stack), key);
		return tag == null ? null : tag.copy();
	}

	@Nullable
	public static ListTag getList(ItemStack stack, String key, int type) {
		ListTag list = getTagList(view(stack), key, type);
		return list == null ? null : list.copy();
	}

	// Compounds

	public static boolean hasKey(@Nullable CompoundTag tag, String key) {
		return tag != null && tag.contains(key);
	}

	private static boolean hasNumber(@Nullable CompoundTag tag, String key) {
		return tag != null && tag.contains(key, Tag.TAG_ANY_NUMERIC);
	}

	public static boolean getBoolean(@Nullable CompoundTag tag, String key) {
		return getBoolean(tag, key, false);
	}

	public static boolean getBoolean(@Nullable CompoundTag tag, String key, boolean fallback) {
		return hasNumber(tag, key) ? tag.getBoolean(key) : fallback;
	}

	public static int getInteger(@Nullable CompoundTag tag, String key) {
		return getInteger(tag, key, 0);
	}

	public static int getInteger(@Nullable CompoundTag tag, String key, int fallback) {
		return hasNumber(tag, key) ? tag.getInt(key) : fallback;
	}

	public static long getLong(@Nullable CompoundTag tag, String key) {
		return getLong(tag, key, 0);
	}

	public static long getLong(@Nullable CompoundTag tag, String key, long fallback) {
		return hasNumber(tag, key) ? tag.getLong(key) : fallback;
	}

	public static float getFloat(@Nullable CompoundTag tag, String key) {
		return getFloat(tag, key, 0);
	}

	public static float getFloat(@Nullable CompoundTag tag, String key, float fallback) {
		return hasNumber(tag, key) ? tag.getFloat(key) : fallback;
	}

	public static double getDouble(@Nullable CompoundTag tag, String key) {
		return getDouble(tag, key, 0);
	}

	public static double getDouble(@Nullable CompoundTag tag, String key, double fallback) {
		return hasNumber(tag, key) ? tag.getDouble(key) : fallback;
	}

	@Nullable
	public static String getString(@Nullable CompoundTag tag, String key) {
		return hasKey(tag, key) ? tag.getString(key) : null;
	}

	@Nullable
	public static UUID getUniqueId(@Nullable CompoundTag tag, String key) {
		return tag != null && tag.hasUUID(key) ? tag.getUUID(key) : null;
	}

	@Nullable
	public static CompoundTag getCompoundTag(@Nullable CompoundTag tag, String key) {
		return hasKey(tag, key) ? tag.getCompound(key) : null;
	}

	@Nullable
	public static CompoundTag getCompound(@Nullable CompoundTag tag, String key) {
		return getCompoundTag(tag, key);
	}

	@Nullable
	public static ListTag getTagList(@Nullable CompoundTag tag, String key, int type) {
		return hasKey(tag, key) ? tag.getList(key, type) : null;
	}

	@Nullable
	public static ListTag getList(@Nullable CompoundTag tag, String key, int type) {
		return getTagList(tag, key, type);
	}

	public static void setInteger(CompoundTag tag, String key, int value) {
		tag.putInt(key, value);
	}

	public static void setInt(CompoundTag tag, String key, int value) {
		tag.putInt(key, value);
	}

	public static void setDouble(CompoundTag tag, String key, double value) {
		tag.putDouble(key, value);
	}

	public static void setFloat(CompoundTag tag, String key, float value) {
		tag.putFloat(key, value);
	}

	public static void setLong(CompoundTag tag, String key, long value) {
		tag.putLong(key, value);
	}

	public static void setBoolean(CompoundTag tag, String key, boolean value) {
		tag.putBoolean(key, value);
	}

	public static void setString(CompoundTag tag, String key, String value) {
		tag.putString(key, value);
	}

	public static void setUniqueId(CompoundTag tag, String key, UUID value) {
		tag.putUUID(key, value);
	}

	public static void setTag(CompoundTag tag, String key, Tag value) {
		tag.put(key, value);
	}

	public static void setCompoundTag(CompoundTag tag, String key, CompoundTag value) {
		tag.put(key, value);
	}

	public static void setTagList(CompoundTag tag, String key, ListTag value) {
		tag.put(key, value);
	}
}

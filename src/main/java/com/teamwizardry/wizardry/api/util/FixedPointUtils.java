package com.teamwizardry.wizardry.api.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Helper class for to convert between fixed point and float point value storage.
 *
 * @author Avatair
 */
public class FixedPointUtils {
	/**
	 * <b>NOTE</b>: Best to be a power of two.
	 */
	public static final float NBT_FIXEDPOINT_GRANULARITY = 2048;

	private FixedPointUtils() {
	}

	public static float fixedToDouble(long fixedVal) {
		return (float) fixedVal / NBT_FIXEDPOINT_GRANULARITY;
	}

	public static float doubleToFixed(double dblVal) {
		return (float) dblVal;
	}

	public static float getDoubleFromNBT(CompoundTag nbt, String key) {
		// See net.minecraft.nbt.NBTBase.NBT_TYPES[] for meaning of type ids.

		byte dataType = nbt.getTagType(key);
		if (dataType == Tag.TAG_DOUBLE) // double
			return (float) nbt.getDouble(key);    // NOTE: For legacy case
		else if (dataType == Tag.TAG_FLOAT)
			return nbt.getFloat(key);
		else if (dataType == Tag.TAG_LONG) {
			return fixedToDouble(nbt.getLong(key));
		}
		return 0;
	}

	public static float getFixedFromNBT(CompoundTag nbt, String key) {
		// See net.minecraft.nbt.NBTBase.NBT_TYPES[] for meaning of type ids.

		byte dataType = nbt.getTagType(key);
		if (dataType == Tag.TAG_DOUBLE)
			return (float) nbt.getDouble(key);    // NOTE: For legacy case
		else if (dataType == Tag.TAG_FLOAT) // byte, short, int, long, float
			return nbt.getFloat(key);
		else if (dataType == Tag.TAG_LONG)
			return fixedToDouble(nbt.getLong(key));
		return 0;
	}

	public static void setFixedToNBT(CompoundTag nbt, String key, float value) {
		nbt.putFloat(key, value);
	}
}

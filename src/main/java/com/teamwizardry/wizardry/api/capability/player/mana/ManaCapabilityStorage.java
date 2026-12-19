package com.teamwizardry.wizardry.api.capability.player.mana;

import net.minecraft.nbt.CompoundTag;

public final class ManaCapabilityStorage {
	private static final String BLOOD_TYPE = "blood_type";
	private static final String MAX_MANA = "max_mana";
	private static final String MAX_BURNOUT = "max_burnout";
	private static final String MANA = "mana";
	private static final String BURNOUT = "burnout";

	private ManaCapabilityStorage() {
	}

	public static CompoundTag write(IManaCapability cap) {
		CompoundTag nbt = new CompoundTag();
		if (cap.getBloodType() != null) nbt.putString(BLOOD_TYPE, cap.getBloodType().id);
		nbt.putDouble(MAX_MANA, cap.getMaxMana());
		nbt.putDouble(MAX_BURNOUT, cap.getMaxBurnout());
		nbt.putDouble(MANA, cap.getMana());
		nbt.putDouble(BURNOUT, cap.getBurnout());
		return nbt;
	}

	public static void read(IManaCapability cap, CompoundTag tag) {
		cap.setMaxMana(tag.getDouble(MAX_MANA));
		cap.setMaxBurnout(tag.getDouble(MAX_BURNOUT));
		cap.setMana(tag.getDouble(MANA));
		cap.setBurnout(tag.getDouble(BURNOUT));
		if (tag.contains(BLOOD_TYPE)) cap.setBloodType(EnumBloodType.getType(tag.getString(BLOOD_TYPE)));
	}
}

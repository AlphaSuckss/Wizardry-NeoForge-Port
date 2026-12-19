package com.teamwizardry.wizardry.lib.features.saving;

import net.minecraft.nbt.Tag;

public interface NBTSerializable<T extends Tag> {
	T serializeNBT();

	void deserializeNBT(T nbt);
}

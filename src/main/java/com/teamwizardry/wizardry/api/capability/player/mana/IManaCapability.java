package com.teamwizardry.wizardry.api.capability.player.mana;

import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;

/**
 * Created by Demoniaque on 8/16/2016.
 */
public interface IManaCapability extends NBTSerializable<CompoundTag> {

	double getMana();

	void setMana(double mana);

	double getMaxMana();

	void setMaxMana(double maxMana);

	double getBurnout();

	void setBurnout(double burnout);

	double getMaxBurnout();

	void setMaxBurnout(double maxBurnout);

	EnumBloodType getBloodType();

	void setBloodType(EnumBloodType bloodType);

	void dataChanged(Entity player);
}

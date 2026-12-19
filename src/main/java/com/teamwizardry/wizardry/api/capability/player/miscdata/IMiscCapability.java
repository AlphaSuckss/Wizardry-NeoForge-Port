package com.teamwizardry.wizardry.api.capability.player.miscdata;

import com.teamwizardry.wizardry.common.entity.EntityFairy;
import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;

import javax.annotation.Nullable;
import java.util.UUID;

public interface IMiscCapability extends NBTSerializable<CompoundTag> {

	void setSelectedFairy(@Nullable UUID fairyUUID);

	@Nullable
	EntityFairy getSelectedFairyEntity(Level world);

	@Nullable
	UUID getSelectedFairyUUID();

	void dataChanged(Entity player);

}

package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.common.module.effects.vanish.VanishTracker;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.Collection;
import java.util.UUID;

/** Everyone who cannot be seen. */
public class PacketSyncVanish extends PacketBase {

	@Save
	public CompoundTag data;

	public PacketSyncVanish() {
	}

	public PacketSyncVanish(Collection<UUID> entities) {
		ListTag list = new ListTag();
		for (UUID entity : entities) list.add(NbtUtils.createUUID(entity));
		data = new CompoundTag();
		data.put("entities", list);
	}

	@Override
	public void handle(MessageContext ctx) {
		VanishTracker.setVanished(data.getList("entities", Tag.TAG_INT_ARRAY).stream().map(NbtUtils::loadUUID).toList());
	}
}

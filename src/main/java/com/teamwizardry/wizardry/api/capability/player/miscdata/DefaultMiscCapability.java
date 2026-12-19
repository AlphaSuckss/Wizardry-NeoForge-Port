package com.teamwizardry.wizardry.api.capability.player.miscdata;

import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.common.network.capability.PacketUpdateMiscCapToClient;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

public class DefaultMiscCapability implements IMiscCapability {
	@Nullable
	private UUID selectedFairy;

	@Override
	public void setSelectedFairy(@Nullable UUID selectedFairy) {
		this.selectedFairy = selectedFairy;
	}

	@Nullable
	@Override
	public EntityFairy getSelectedFairyEntity(Level world) {
		if (selectedFairy == null) return null;
		if (world instanceof ServerLevel server) return server.getEntity(selectedFairy) instanceof EntityFairy fairy ? fairy : null;
		return ClientAccess.find(world, selectedFairy);
	}

	@Nullable
	@Override
	public UUID getSelectedFairyUUID() {
		return selectedFairy;
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag nbt = new CompoundTag();
		if (selectedFairy != null) nbt.putUUID("fairy_selected", selectedFairy);
		return nbt;
	}

	@Override
	public void deserializeNBT(CompoundTag compound) {
		selectedFairy = NBTHelper.getUniqueId(compound, "fairy_selected");
	}

	@Override
	public void dataChanged(Entity entity) {
		if (entity instanceof ServerPlayer player) PacketHandler.NETWORK.sendTo(new PacketUpdateMiscCapToClient(serializeNBT()), player);
	}

	private static final class ClientAccess {
		@Nullable
		private static EntityFairy find(Level world, UUID id) {
			for (Entity entity : ((ClientLevel) world).entitiesForRendering())
				if (entity instanceof EntityFairy fairy && fairy.getUUID().equals(id)) return fairy;
			return null;
		}
	}
}

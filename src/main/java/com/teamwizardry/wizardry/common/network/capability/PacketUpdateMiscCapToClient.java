package com.teamwizardry.wizardry.common.network.capability;

import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.api.capability.player.miscdata.IMiscCapability;
import com.teamwizardry.wizardry.api.capability.player.miscdata.MiscCapabilityProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import net.neoforged.api.distmarker.Dist;


/**
 * Created by Demoniaque on 8/16/2016.
 */
public class PacketUpdateMiscCapToClient extends PacketBase {

	@Save
	public CompoundTag tags;

	public PacketUpdateMiscCapToClient() {
	}

	public PacketUpdateMiscCapToClient(CompoundTag tag) {
		tags = tag;
	}

	@Override
	public void handle(MessageContext ctx) {
		if (ctx.side.isServer()) return;

		Player player = LibrarianLib.PROXY.getClientPlayer();

		IMiscCapability cap = MiscCapabilityProvider.getCap(player);

		if (cap != null) {
			cap.deserializeNBT(tags);
		}
	}
}

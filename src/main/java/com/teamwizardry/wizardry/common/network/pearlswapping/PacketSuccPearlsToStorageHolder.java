package com.teamwizardry.wizardry.common.network.pearlswapping;

import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;

public class PacketSuccPearlsToStorageHolder extends PacketBase {

	public PacketSuccPearlsToStorageHolder() {
	}

	@Override
	public void handle(MessageContext ctx) {
		ServerPlayer player = ctx.getServerHandler().player();

		ItemStack stack = player.getMainHandItem();

		if (stack.getItem() instanceof IPearlStorageHolder) {
			IPearlStorageHolder holder = (IPearlStorageHolder) stack.getItem();
			int originalPearlCount = holder.getPearlCount(stack);

			holder.succPearls(player);

			PacketHandler.NETWORK.sendTo(new PacketUpdatePearlGUI(originalPearlCount, holder.getPearlCount(stack), null, NBTHelper.getNBT(stack)), player);
		}
	}
}

package com.teamwizardry.wizardry.common.network.pearlswapping;

import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;

public class PacketRemovePearlFromBelt extends PacketBase {

	@Save
	public int index;

	public PacketRemovePearlFromBelt() {
	}

	public PacketRemovePearlFromBelt(int index) {
		this.index = index;
	}


	@Override
	public void handle(MessageContext ctx) {
		ServerPlayer player = ctx.getServerHandler().player();

		ItemStack stack = player.getMainHandItem();

		if (stack.getItem() instanceof IPearlStorageHolder) {
			IPearlStorageHolder holder = (IPearlStorageHolder) stack.getItem();
			if (index < 0 || index >= holder.getPearls(stack).getSlots()) return;
			int originalPearlCount = holder.getPearlCount(stack);

			ItemStack pearl = holder.removePearl(stack, index, true);
			if (!pearl.isEmpty() && !player.addItem(pearl)) player.drop(pearl, false);

			int newPearlCount = holder.getPearlCount(stack);

			PacketHandler.NETWORK.sendTo(new PacketUpdatePearlGUI(originalPearlCount, newPearlCount, index, null, NBTHelper.getNBT(stack)), player);
		}
	}
}

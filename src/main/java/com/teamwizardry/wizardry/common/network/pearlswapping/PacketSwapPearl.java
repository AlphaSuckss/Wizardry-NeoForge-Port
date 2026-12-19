package com.teamwizardry.wizardry.common.network.pearlswapping;

import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;

public class PacketSwapPearl extends PacketBase {

	@Save
	public int index;

	public PacketSwapPearl() {
	}

	public PacketSwapPearl(int index) {
		this.index = index;
	}

	@Override
	public void handle(MessageContext ctx) {
		ServerPlayer player = ctx.getServerHandler().player();

		ItemStack swappable = player.getMainHandItem();

		ItemStack storageStack = BaublesSupport.getPearlBelt(player);
		if (storageStack.isEmpty()) return;
		IPearlStorageHolder holder = (IPearlStorageHolder) storageStack.getItem();
		int originalPearlCount = holder.getPearlCount(storageStack);

		if (index < 0 || index >= holder.getPearls(storageStack).getSlots()) return;
		// A blank pearl has nothing to give.
		if (SpellUtils.getSpell(holder.getPearls(storageStack).getStackInSlot(index)) != null && swappable.getItem() instanceof IPearlSwappable) {
			ItemStack pearl = ((IPearlSwappable) swappable.getItem()).swapPearl(swappable, holder.removePearl(storageStack, index, false));
			if (!pearl.isEmpty() && !holder.addPearl(storageStack, pearl, false) && !player.addItem(pearl)) player.drop(pearl, false);
			// An empty staff gives nothing back, and the belt's screen expects no gaps.
			holder.sortInv(holder.getPearls(storageStack));
		}

		PacketHandler.NETWORK.sendTo(new PacketUpdatePearlGUI(originalPearlCount, holder.getPearlCount(storageStack), index, NBTHelper.getNBT(swappable), NBTHelper.getNBT(storageStack)), player);
	}
}

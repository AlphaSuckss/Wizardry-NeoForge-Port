package com.teamwizardry.wizardry.common.network.pearlswapping;

import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.client.gui.pearlswap.GuiPearlSwap;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

public class PacketUpdatePearlGUI extends PacketBase {

	@Save
	public int index = -1;
	@Save
	public int originalPearlCount;
	@Save
	public int newPearlCount;
	@Save
	@Nullable
	public CompoundTag swappableNBT;
	@Save
	@Nullable
	public CompoundTag storageNBT;

	public PacketUpdatePearlGUI() {
	}

	public PacketUpdatePearlGUI(int originalPearlCount, int newPearlCount, @Nullable CompoundTag swappableNBT, @Nullable CompoundTag storageNBT) {
		this.originalPearlCount = originalPearlCount;
		this.newPearlCount = newPearlCount;
		this.swappableNBT = swappableNBT;
		this.storageNBT = storageNBT;
	}

	public PacketUpdatePearlGUI(int originalPearlCount, int newPearlCount, int index, @Nullable CompoundTag swappableNBT, @Nullable CompoundTag storageNBT) {
		this.originalPearlCount = originalPearlCount;
		this.newPearlCount = newPearlCount;
		this.index = index;
		this.swappableNBT = swappableNBT;
		this.storageNBT = storageNBT;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void handle(MessageContext ctx) {
		Screen currentScreen = Minecraft.getInstance().screen;
		Player player = Minecraft.getInstance().player;

		if (swappableNBT != null) {
			ItemStack heldItem = player.getMainHandItem();
			if (heldItem.getItem() instanceof IPearlSwappable) {
				NBTHelper.setNBT(heldItem, swappableNBT);
			}
		}

		if (storageNBT != null) {
			ItemStack heldItem = player.getMainHandItem();
			if (heldItem.getItem() instanceof IPearlStorageHolder) {
				NBTHelper.setNBT(heldItem, storageNBT);
			} else {
				ItemStack stack = BaublesSupport.getPearlBelt(player);
				if (stack.getItem() instanceof IPearlStorageHolder) {
					NBTHelper.setNBT(stack, storageNBT);
				}
			}
		}

		if (currentScreen instanceof GuiPearlSwap) {
			((GuiPearlSwap) currentScreen).update(originalPearlCount, newPearlCount, index);
		}
	}
}

package com.teamwizardry.wizardry.common.item.pearlbelt;

import com.google.common.collect.MapMaker;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.capability.item.ProxiedItemStackHandler;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.client.gui.GuiHandler;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.function.BiFunction;

/** Holds spell pearls to swap into a staff. Works from anywhere in the inventory. */
public class ItemPearlBelt extends ItemMod implements IPearlStorageHolder, INacreProduct.INacreDecayProduct {
	public ItemPearlBelt() {
		super("pearl_belt", new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		if (world.isClientSide && hand == InteractionHand.MAIN_HAND) GuiHandler.openPearlSwap();
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public IItemHandler getPearls(ItemStack stack) {
		return new ProxiedItemStackHandler(stack, ConfigValues.pearlBeltInvSize) {
			@Override
			public int getSlotLimit(int slot) {
				return 1;
			}
		};
	}

	/** The picture shows up to six pearls. */
	public float getShownPearls(ItemStack stack) {
		int count = 0;
		for (ItemStack pearl : lookAtPearls(stack)) if (!pearl.isEmpty()) count++;
		return Math.min(6, count);
	}

	@Override
	public int getPearlCount(ItemStack belt) {
		int count = 0;
		for (ItemStack pearl : lookAtPearls(belt)) if (!pearl.isEmpty()) count++;
		return count;
	}

	/** For drawing belts. Their data is never changed, only replaced, so it is read once. The keys are compared by identity. */
	private static final Map<CustomData, List<ItemStack>> PEARLS = new MapMaker().weakKeys().makeMap();

	private List<ItemStack> lookAtPearls(ItemStack belt) {
		CustomData data = belt.get(DataComponents.CUSTOM_DATA);
		if (data == null) return List.of();
		return PEARLS.computeIfAbsent(data, key -> {
			IItemHandler pearls = getPearls(belt);
			List<ItemStack> list = new ArrayList<>();
			for (int i = 0; i < pearls.getSlots(); i++) list.add(pearls.getStackInSlot(i));
			return list;
		});
	}

	@Override
	public BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		BiFunction<ItemStack, Integer, Integer> pearlColor = INacreDecayProduct.super.getItemColorFunction();
		return (belt, tintIndex) -> {
			if (tintIndex <= 0 || tintIndex > ConfigValues.pearlBeltInvSize) return 0xFFFFFF;
			List<ItemStack> pearls = lookAtPearls(belt);
			ItemStack pearl = tintIndex <= pearls.size() ? pearls.get(tintIndex - 1) : ItemStack.EMPTY;
			return pearl.isEmpty() ? 0xFFFFFF : pearlColor.apply(pearl, 0);
		};
	}
}

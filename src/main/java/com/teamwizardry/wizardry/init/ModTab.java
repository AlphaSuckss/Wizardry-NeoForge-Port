package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;

public final class ModTab {
	private static final List<Item> ITEMS = new ArrayList<>();

	private ModTab() {
	}

	public static void add(Item item) {
		ITEMS.add(item);
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.CREATIVE_MODE_TAB, Wizardry.location("wizardry"), () -> CreativeModeTab.builder()
				.title(Component.translatable("itemGroup.wizardry"))
				.icon(() -> new ItemStack(ModItems.BOOK))
				.displayItems((parameters, output) -> {
					List<ItemStack> stacks = new ArrayList<>();
					for (Item item : ITEMS) {
						if (item instanceof ItemMod mod) mod.getSubItems(stacks);
						else stacks.add(new ItemStack(item));
					}
					output.acceptAll(stacks);
				}).build());
	}
}

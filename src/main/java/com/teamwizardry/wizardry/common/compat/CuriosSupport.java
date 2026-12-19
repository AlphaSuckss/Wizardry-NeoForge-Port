package com.teamwizardry.wizardry.common.compat;

import com.teamwizardry.wizardry.init.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.function.Predicate;

/**
 * Halos, the cape and the pearl belt in Curios slots. Only touch this class when Curios is loaded.
 * Which slots they fit in is set by the item tags in data/curios.
 */
public final class CuriosSupport {
	private CuriosSupport() {
	}

	public static void init() {
		ICurioItem worn = new ICurioItem() {
			@Override
			public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
				return true;
			}
		};
		CuriosApi.registerCurio(ModItems.FAKE_HALO, worn);
		CuriosApi.registerCurio(ModItems.REAL_HALO, worn);
		CuriosApi.registerCurio(ModItems.CREATIVE_HALO, worn);
		CuriosApi.registerCurio(ModItems.CAPE, worn);
	}

	/** Returns the first match in the Curios slots, or an empty stack. */
	public static ItemStack find(Player player, Predicate<ItemStack> type, boolean shownOnly) {
		ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElse(null);
		if (inventory == null) return ItemStack.EMPTY;
		for (ICurioStacksHandler handler : inventory.getCurios().values()) {
			for (int i = 0; i < handler.getStacks().getSlots(); i++) {
				ItemStack stack = handler.getStacks().getStackInSlot(i);
				if (type.test(stack) && (!shownOnly || i >= handler.getRenders().size() || handler.getRenders().get(i))) return stack;
			}
		}
		return ItemStack.EMPTY;
	}
}

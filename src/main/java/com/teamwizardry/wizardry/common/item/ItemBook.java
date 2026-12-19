package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.client.gui.GuiHandler;
import com.teamwizardry.wizardry.common.advancement.IPickupAchievement;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;

/** The guide book. It can also hold a spell from the worktable. */
public class ItemBook extends ItemMod implements IPickupAchievement {
	public ItemBook() {
		super("book", new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (world.isClientSide) GuiHandler.openBook(stack);
		return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
	}

	@Override
	public String getAdvancementOnPickup() {
		return "advancement_book";
	}
}

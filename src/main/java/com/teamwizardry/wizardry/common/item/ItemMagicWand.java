package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** A tool for testers: gives a fully aged cape. */
public class ItemMagicWand extends ItemMod {
	public ItemMagicWand() {
		super("magic_wand", new Properties().stacksTo(1).rarity(Rarity.EPIC));
	}

	@Override
	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ) {
		if (!player.isCreative()) return InteractionResult.PASS;
		if (world.isClientSide) return InteractionResult.SUCCESS;
		ItemStack cape = new ItemStack(ModItems.CAPE);
		NBTHelper.setInt(cape, "maxTick", 1000000);
		ItemHandlerHelper.giveItemToPlayer(player, cape);
		return InteractionResult.SUCCESS;
	}
}

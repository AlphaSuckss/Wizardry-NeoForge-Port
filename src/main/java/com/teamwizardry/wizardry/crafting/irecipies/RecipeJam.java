package com.teamwizardry.wizardry.crafting.irecipies;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModRecipes;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class RecipeJam extends SpecialRecipe {
	public RecipeJam(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level world) {
		return isExactly(inv, is(ModItems.JAR_ITEM, 2), is(Items.GOLDEN_SWORD));
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
		ItemStack jamJar = ItemMod.stack(ModItems.JAR_ITEM, 1, 1);
		NBTHelper.setInt(jamJar, NBTConstants.NBT.FAIRY_COLOR, NBTHelper.getInteger(NBTHelper.getCompound(find(inv, is(ModItems.JAR_ITEM)), "fairy"), "primary_color", 0xFFFFFF));
		return jamJar;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput inv) {
		return remaining(inv, stack -> {
			if (!stack.is(Items.GOLDEN_SWORD) || stack.getDamageValue() + 1 >= stack.getMaxDamage()) return null;
			ItemStack sword = stack.copyWithCount(1);
			sword.setDamageValue(sword.getDamageValue() + 1);
			return sword;
		});
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.JAM;
	}
}

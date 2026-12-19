package com.teamwizardry.wizardry.crafting.irecipies;

import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModRecipes;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

public class RecipeSteroidSyringe extends SpecialRecipe {
	public RecipeSteroidSyringe(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput inv, Level world) {
		// The old mod had two recipes, with and without a mana orb.
		return isExactly(inv, is(ModItems.SYRINGE, 0), is(ModFluids.MANA.source.getBucket()), is(ModFluids.NACRE.source.getBucket()), is(Items.LAVA_BUCKET), is(ModItems.DEVIL_DUST))
				|| isExactly(inv, is(ModItems.SYRINGE, 0), is(ModFluids.MANA.source.getBucket()), is(ModFluids.NACRE.source.getBucket()), is(Items.LAVA_BUCKET), is(ModItems.DEVIL_DUST), is(ModItems.ORB, 1));
	}

	@Override
	public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
		return ItemMod.stack(ModItems.SYRINGE, 1, 2);
	}

	@Override
	public List<Ingredient> getShownIngredients() {
		return List.of(Ingredient.of(ModItems.SYRINGE), Ingredient.of(ModFluids.MANA.source.getBucket()), Ingredient.of(ModFluids.NACRE.source.getBucket()), Ingredient.of(Items.LAVA_BUCKET), Ingredient.of(ModItems.DEVIL_DUST));
	}

	@Override
	public ItemStack getShownResult() {
		return ItemMod.stack(ModItems.SYRINGE, 1, 2);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.STEROID_SYRINGE;
	}
}

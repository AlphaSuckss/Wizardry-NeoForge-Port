package com.teamwizardry.wizardry.crafting;

import java.util.LinkedHashSet;
import com.teamwizardry.wizardry.api.block.ICraftingPlateRecipe;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.crafting.craftingplaterecipes.FairyJarRecipe;
import com.teamwizardry.wizardry.crafting.craftingplaterecipes.PearlInfusionRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

public final class CraftingPlateRecipeManager {

	private static final Set<ICraftingPlateRecipe> recipes = new LinkedHashSet<>();

	static {
		addRecipe(new PearlInfusionRecipe());
		addRecipe(new FairyJarRecipe());
	}

	private CraftingPlateRecipeManager() {
	}

	@Nullable
	public static ICraftingPlateRecipe getRecipeForItem(ItemStack stack) {
		for (ICraftingPlateRecipe recipe : recipes) {
			if (recipe.doesRecipeExistForItem(stack)) {
				return recipe;
			}
		}
		return null;
	}

	@Nullable
	public static ICraftingPlateRecipe getRecipe(Level world, BlockPos pos, ItemStack stack) {
		for (ICraftingPlateRecipe recipe : recipes) {
			if (recipe.doesRecipeExistForItem(stack) || stack.isEmpty() && recipe.doesRecipeExistInWorld(world, pos)) {
				return recipe;
			}
		}
		return null;
	}

	public static void addRecipe(ICraftingPlateRecipe recipe) {
		recipes.add(recipe);
	}

	public static boolean doesRecipeExistForItem(ItemStack stack) {
		for (ICraftingPlateRecipe recipe : recipes) {
			if (recipe.doesRecipeExistForItem(stack)) {
				return true;
			}
		}
		return false;
	}

	public static boolean doesRecipeExist(Level world, BlockPos pos, ItemStack stack) {
		for (ICraftingPlateRecipe recipe : recipes) {
			if (recipe.doesRecipeExistForItem(stack) || stack.isEmpty() && recipe.doesRecipeExistInWorld(world, pos)) {
				return true;
			}
		}
		return false;
	}

	public static boolean tick(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler, Function<IManaCapability, Double> consumeMana) {
		ICraftingPlateRecipe recipe = null;

		for (ICraftingPlateRecipe search : recipes) {
			if (search.doesRecipeExistForItem(input) || input.isEmpty() && search.doesRecipeExistInWorld(world, pos)) {
				recipe = search;
				break;
			}
		}
		if (recipe == null) return false;

		if (!recipe.isDone(world, pos, input)) {
			recipe.tick(world, pos, input, inventoryHandler, consumeMana);
		} else if (!world.isClientSide) {
			return recipe.complete(world, pos, input, inventoryHandler);
		}
		return false;
	}

}

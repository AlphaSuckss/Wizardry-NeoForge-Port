package com.teamwizardry.wizardry.crafting.irecipies;

import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** A crafting recipe that looks at what is in the items. The order of the items does not matter. */
public abstract class SpecialRecipe extends CustomRecipe {
	protected SpecialRecipe(CraftingBookCategory category) {
		super(category);
	}

	/** The items in the grid, without the empty slots. */
	protected static List<ItemStack> items(CraftingInput input) {
		return input.items().stream().filter(stack -> !stack.isEmpty()).toList();
	}

	/** Finds an item that fits. */
	protected static ItemStack find(CraftingInput input, Predicate<ItemStack> test) {
		return items(input).stream().filter(test).findFirst().orElse(ItemStack.EMPTY);
	}

	/** Whether there is exactly one item for each test, and nothing else. */
	@SafeVarargs
	protected static boolean isExactly(CraftingInput input, Predicate<ItemStack>... tests) {
		List<ItemStack> left = new ArrayList<>(items(input));
		if (left.size() != tests.length) return false;
		for (Predicate<ItemStack> test : tests) {
			ItemStack found = left.stream().filter(test).findFirst().orElse(null);
			if (found == null) return false;
			left.remove(found);
		}
		return true;
	}

	protected static Predicate<ItemStack> is(Item item) {
		return stack -> stack.is(item);
	}

	protected static Predicate<ItemStack> is(Item item, int variant) {
		return stack -> stack.is(item) && ItemMod.getVariant(stack) == variant;
	}

	/** What the guide book shows. */
	public List<Ingredient> getShownIngredients() {
		return List.of();
	}

	public ItemStack getShownResult() {
		return ItemStack.EMPTY;
	}

	/** Changes what stays in the grid. */
	protected NonNullList<ItemStack> remaining(CraftingInput input, Function<ItemStack, ItemStack> change) {
		NonNullList<ItemStack> remaining = super.getRemainingItems(input);
		for (int i = 0; i < input.size(); i++) {
			ItemStack changed = input.getItem(i).isEmpty() ? null : change.apply(input.getItem(i));
			if (changed != null) remaining.set(i, changed);
		}
		return remaining;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 2;
	}
}

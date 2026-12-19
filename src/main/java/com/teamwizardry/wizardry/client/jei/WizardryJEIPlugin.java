package com.teamwizardry.wizardry.client.jei;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.crafting.SyncedRecipes;
import com.teamwizardry.wizardry.crafting.irecipies.SpecialRecipe;
import com.teamwizardry.wizardry.init.ModDataComponents;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Shows what fire and pools of mana make in JEI. Only JEI loads this class. */
@JeiPlugin
public class WizardryJEIPlugin implements IModPlugin {
	private static final ISubtypeInterpreter<ItemStack> VARIANT = new ISubtypeInterpreter<>() {
		@Nullable
		@Override
		public Object getSubtypeData(ItemStack stack, UidContext context) {
			return stack.getOrDefault(ModDataComponents.VARIANT, 0);
		}

		@Override
		public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
			return String.valueOf(ItemMod.getVariant(stack));
		}
	};

	@Override
	public ResourceLocation getPluginUid() {
		return Wizardry.location("jei");
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		for (Item item : ModItems.all())
			if (item instanceof ItemMod mod && mod.getVariants().length > 1) registration.registerSubtypeInterpreter(item, VARIANT);
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new FireCraftingCategory(registration.getJeiHelpers().getGuiHelper()), new FluidCraftingCategory(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addRecipes(FireCraftingCategory.TYPE, SyncedRecipes.get().fire());
		registration.addRecipes(FluidCraftingCategory.TYPE, SyncedRecipes.get().fluid());

		// JEI leaves out recipes that look inside their items, such as filling a syringe.
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		List<RecipeHolder<CraftingRecipe>> special = new ArrayList<>();
		for (RecipeHolder<?> recipe : level.getRecipeManager().getRecipes()) {
			if (!(recipe.value() instanceof SpecialRecipe shown) || shown.getShownIngredients().isEmpty() || shown.getShownResult().isEmpty()) continue;
			NonNullList<Ingredient> ingredients = NonNullList.copyOf(shown.getShownIngredients());
			special.add(new RecipeHolder<>(recipe.id().withPrefix("jei/"), new ShapelessRecipe("", CraftingBookCategory.MISC, shown.getShownResult(), ingredients)));
		}
		registration.addRecipes(RecipeTypes.CRAFTING, special);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalysts(FireCraftingCategory.TYPE, Items.FIRE_CHARGE, Items.FLINT_AND_STEEL);
		registration.addRecipeCatalyst(ItemMod.stack(ModItems.ORB, 1, 1), FluidCraftingCategory.TYPE);
	}
}

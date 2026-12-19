package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.crafting.irecipies.RecipeJam;
import com.teamwizardry.wizardry.crafting.irecipies.RecipeManaSyringe;
import com.teamwizardry.wizardry.crafting.irecipies.RecipeMountPearl;
import com.teamwizardry.wizardry.crafting.irecipies.RecipeSteroidSyringe;
import com.teamwizardry.wizardry.crafting.irecipies.RecipeUnmountPearl;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class ModRecipes {
	public static final RecipeSerializer<RecipeJam> JAM = new SimpleCraftingRecipeSerializer<>(RecipeJam::new);
	public static final RecipeSerializer<RecipeMountPearl> MOUNT_PEARL = new SimpleCraftingRecipeSerializer<>(RecipeMountPearl::new);
	public static final RecipeSerializer<RecipeUnmountPearl> UNMOUNT_PEARL = new SimpleCraftingRecipeSerializer<>(RecipeUnmountPearl::new);
	public static final RecipeSerializer<RecipeManaSyringe> MANA_SYRINGE = new SimpleCraftingRecipeSerializer<>(RecipeManaSyringe::new);
	public static final RecipeSerializer<RecipeSteroidSyringe> STEROID_SYRINGE = new SimpleCraftingRecipeSerializer<>(RecipeSteroidSyringe::new);

	private ModRecipes() {
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.RECIPE_SERIALIZER, helper -> {
			helper.register(Wizardry.location("jam"), JAM);
			helper.register(Wizardry.location("mount_pearl"), MOUNT_PEARL);
			helper.register(Wizardry.location("unmount_pearl"), UNMOUNT_PEARL);
			helper.register(Wizardry.location("mana_syringe"), MANA_SYRINGE);
			helper.register(Wizardry.location("steroid_syringe"), STEROID_SYRINGE);
		});
	}
}

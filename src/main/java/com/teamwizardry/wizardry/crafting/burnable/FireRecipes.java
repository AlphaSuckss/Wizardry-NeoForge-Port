package com.teamwizardry.wizardry.crafting.burnable;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashMap;
import java.util.Map;

/** Loads what fire turns items into from data packs, at data/(namespace)/fire_recipes. */
public class FireRecipes extends SimpleJsonResourceReloadListener {
	public static final Map<Ingredient, FireRecipe> RECIPES = new LinkedHashMap<>();

	public FireRecipes() {
		super(new Gson(), "fire_recipes");
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
		RECIPES.clear();
		files.forEach((id, element) -> {
			try {
				JsonObject json = GsonHelper.convertToJsonObject(element, "recipe");
				DynamicOps<JsonElement> ops = makeConditionalOps();
				RECIPES.put(Ingredient.CODEC_NONEMPTY.parse(ops, json.get("input")).getOrThrow(),
						new FireRecipe(ItemStack.STRICT_CODEC.parse(ops, json.get("output")).getOrThrow(), GsonHelper.getAsInt(json, "duration", 200)));
			} catch (RuntimeException e) {
				Wizardry.LOGGER.error("Could not load the fire recipe {}", id, e);
			}
		});
		Wizardry.LOGGER.info("Loaded {} fire recipes", RECIPES.size());
	}
}

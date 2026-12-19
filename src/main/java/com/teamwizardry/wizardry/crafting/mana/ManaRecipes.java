package com.teamwizardry.wizardry.crafting.mana;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.item.IPotionEffectExplodable;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Loads fluid recipes from data packs, at data/(namespace)/fluid_recipes. */
public class ManaRecipes extends SimpleJsonResourceReloadListener {
	public static final List<FluidRecipe> RECIPES = new ArrayList<>();

	public ManaRecipes() {
		super(new Gson(), "fluid_recipes");
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
		RECIPES.clear();
		files.forEach((id, json) -> {
			try {
				RECIPES.add(FluidRecipe.fromJson(id, GsonHelper.convertToJsonObject(json, "recipe"), makeConditionalOps()));
			} catch (RuntimeException e) {
				Wizardry.LOGGER.error("Could not load the fluid recipe {}", id, e);
			}
		});
		Wizardry.LOGGER.info("Loaded {} fluid recipes", RECIPES.size());
	}

	/** Pearls dissolve in mana and let their power out. */
	public static class ExplodableCrafter extends FluidCraftInstance {
		public ExplodableCrafter() {
			super("explodable", 200, ModFluids.MANA.source);
		}

		private static Optional<ItemEntity> find(List<ItemEntity> items) {
			return items.stream().filter(entity -> entity.getItem().getItem() instanceof IPotionEffectExplodable).findFirst();
		}

		@Override
		public boolean isValid(Level world, BlockPos pos, List<ItemEntity> items) {
			return fluid.isSame(world.getFluidState(pos).getType()) && find(items).isPresent();
		}

		@Override
		public void tick(Level world, BlockPos pos, List<ItemEntity> items) {
			super.tick(world, pos, items);
			if (currentDuration % 40 == 0) world.playSound(null, pos, ModSounds.BUBBLING, SoundSource.AMBIENT, 0.7F, RandUtil.nextFloat() * 0.4F + 0.8F);
		}

		@Override
		public void finish(Level world, BlockPos pos, List<ItemEntity> items) {
			find(items).ifPresent(item -> {
				((IPotionEffectExplodable) item.getItem().getItem()).explode(item);
				world.removeBlock(pos, false);
				item.discard();
				world.playSound(null, item.getX(), item.getY(), item.getZ(), ModSounds.GLASS_BREAK, SoundSource.AMBIENT, 0.5F, RandUtil.nextFloat() * 0.4F + 0.8F);
			});
		}
	}
}

package com.teamwizardry.wizardry.api.block;

import net.minecraft.resources.ResourceLocation;
import com.teamwizardry.wizardry.crafting.mana.FluidCraftInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Runs the crafts that happen in fluids. */
public final class FluidTracker {
	public static final FluidTracker INSTANCE = new FluidTracker();

	private final Map<Level, Map<BlockPos, List<FluidCraftInstance>>> crafters = new WeakHashMap<>();

	private FluidTracker() {
	}

	public void addManaCraft(Level world, BlockPos pos, FluidCraftInstance crafter) {
		if (!crafter.getFluid().isSame(world.getFluidState(pos).getType())) return;
		List<FluidCraftInstance> here = crafters.computeIfAbsent(world, w -> new HashMap<>()).computeIfAbsent(pos.immutable(), p -> new ArrayList<>());
		if (here.stream().noneMatch(crafter::isSame)) here.add(crafter);
	}

	public boolean isCrafting(Level world, BlockPos pos, ResourceLocation recipe) {
		Map<BlockPos, List<FluidCraftInstance>> all = crafters.get(world);
		List<FluidCraftInstance> here = all == null ? null : all.get(pos);
		return here != null && here.stream().anyMatch(crafter -> crafter.isNamed(recipe.toString()));
	}

	public void tick(Level world) {
		Map<BlockPos, List<FluidCraftInstance>> all = crafters.remove(world);
		if (all == null) return;
		all.forEach((pos, list) -> {
			if (!world.isLoaded(pos)) return;
			List<ItemEntity> items = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
			for (FluidCraftInstance crafter : list) {
				if (!crafter.isValid(world, pos, items)) continue;
				crafter.tick(world, pos, items);
				if (crafter.isFinished()) crafter.finish(world, pos, items);
				else crafters.computeIfAbsent(world, w -> new HashMap<>()).computeIfAbsent(pos, p -> new ArrayList<>()).add(crafter);
			}
		});
	}
}

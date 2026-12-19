package com.teamwizardry.wizardry.api.block;

import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.function.Function;

public interface ICraftingPlateRecipe {

	/** The blast of a finished craft. */
	static void knockAway(Level world, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		for (Entity entity : world.getEntities(null, new AABB(pos).inflate(32))) {
			double distance = entity.position().distanceTo(center);
			double strength = 3 * (0.8 * distance / (-0.8 * distance - 1) + 1);
			entity.setDeltaMovement(entity.position().subtract(center).normalize().scale(strength));
			entity.fallDistance = 0;
			entity.hurtMarked = true;
		}
	}

	boolean doesRecipeExistForItem(ItemStack stack);

	boolean doesRecipeExistInWorld(Level world, BlockPos pos);

	void tick(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler, Function<IManaCapability, Double> consumeMana);

	boolean isDone(Level world, BlockPos pos, ItemStack input);

	/** @return whether something was made */
	boolean complete(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler);

	void canceled(Level world, BlockPos pos, ItemStack stack);

	@OnlyIn(Dist.CLIENT)
	void renderInput(Level world, BlockPos pos, ItemStack input, float partialTicks);
}

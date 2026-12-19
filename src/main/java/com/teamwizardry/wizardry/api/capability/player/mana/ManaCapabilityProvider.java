package com.teamwizardry.wizardry.api.capability.player.mana;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModCapabilities;
import com.teamwizardry.wizardry.init.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;

import javax.annotation.Nullable;

/** Finds the mana store of players, items and blocks. */
public final class ManaCapabilityProvider {
	public static final BlockCapability<IManaCapability, Direction> BLOCK = BlockCapability.createSided(Wizardry.location("mana"), IManaCapability.class);

	private ManaCapabilityProvider() {
	}

	@Nullable
	public static IManaCapability getCap(Entity entity) {
		return entity instanceof Player ? entity.getData(ModCapabilities.MANA) : null;
	}

	@Nullable
	public static IManaCapability getCap(Level world, BlockPos pos, Direction facing) {
		return world.isLoaded(pos) ? world.getCapability(BLOCK, pos, facing) : null;
	}

	@Nullable
	public static IManaCapability getCap(ItemStack stack) {
		return stack.has(ModDataComponents.MANA) ? new ItemManaCapability(stack) : null;
	}
}

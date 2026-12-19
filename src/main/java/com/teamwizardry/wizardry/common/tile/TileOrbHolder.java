package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.block.TileManaNode;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.item.ICooldownSpellCaster;
import com.teamwizardry.wizardry.api.item.IManaCell;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.module.ModuleInventory;
import com.teamwizardry.wizardry.lib.features.saving.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

public class TileOrbHolder extends TileManaNode implements ICooldownSpellCaster {
	@Module
	public final ModuleInventory inventory = new ModuleInventory(new ItemStackHandler() {
		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return stack.getItem() instanceof IManaCell;
		}

		@Override
		protected void onContentsChanged(int slot) {
			markDirty();
		}
	});

	public TileOrbHolder(BlockPos pos, BlockState state) {
		super(ModTiles.ORB_HOLDER, pos, state, 300, 300);
	}

	@Nullable
	@Override
	public IManaCapability getWizardryCap() {
		return containsCell() ? ManaCapabilityProvider.getCap(getItemStack()) : null;
	}

	@Override
	public Vec3 getOffset() {
		return new Vec3(0, 0.5, 0);
	}

	@Override
	public void update() {
		super.update();
		if (containsCell()) ModItems.ORB.onUpdate(getItemStack(), level, null, 0, true);
	}

	public boolean containsCell() {
		return getItemStack().getItem() instanceof IManaCell;
	}

	public ItemStack getItemStack() {
		return inventory.getHandler().getStackInSlot(0);
	}

	public void setItemStack(ItemStack stack) {
		inventory.getHandler().setStackInSlot(0, stack);
	}
}

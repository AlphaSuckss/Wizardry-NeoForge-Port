package com.teamwizardry.wizardry.common.tile;

import net.neoforged.neoforge.items.IItemHandler;
import com.teamwizardry.wizardry.api.block.TileManaNode;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.crafting.CraftingPlateRecipeManager;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.module.ModuleInventory;
import com.teamwizardry.wizardry.lib.features.saving.Module;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.List;

public class TileCraftingPlate extends TileManaNode {
	private static final List<BlockPos> HOLDERS = List.of(new BlockPos(3, 2, 3), new BlockPos(-3, 2, 3), new BlockPos(3, 2, -3), new BlockPos(-3, 2, -3));

	@Module
	public ModuleInventory realInventory = new ModuleInventory(new ItemStackHandler(1000) {
		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		protected void onContentsChanged(int slot) {
			markDirty();
		}
	});
	@Module
	public ModuleInventory input = new ModuleInventory(new ItemStackHandler() {
		@Override
		protected void onContentsChanged(int slot) {
			markDirty();
		}

		@Override
		protected int getStackLimit(int slot, ItemStack stack) {
			return CraftingPlateRecipeManager.doesRecipeExistForItem(stack) ? 1 : 0;
		}
	});
	@Module
	public ModuleInventory output = new ModuleInventory(new ItemStackHandler() {
		@Override
		protected void onContentsChanged(int slot) {
			markDirty();
		}
	});
	@Save
	public boolean revealStructure = true;
	public int suckingCooldown = 0;

	public TileCraftingPlate(BlockPos pos, BlockState state) {
		super(ModTiles.CRAFTING_PLATE, pos, state, 0, 0);
	}

	@Nullable
	@Override
	public IManaCapability getWizardryCap() {
		return ManaCapabilityProvider.getCap(getInput());
	}

	@Override
	public void onSuckFrom(TileManaNode from) {
		suckingCooldown = 10;
	}

	@Override
	public boolean suckManaAutomatically() {
		return false;
	}

	@Override
	public void update() {
		super.update();
		if (suckingCooldown > 0) suckingCooldown--;
		if (!isStructureComplete()) return;

		if (!level.isClientSide) {
			joinStructure(worldPosition, false, false);
			for (BlockPos relative : HOLDERS)
				if (level.getBlockEntity(worldPosition.offset(relative)) instanceof TileOrbHolder holder) holder.joinStructure(worldPosition, true, false);
			if (!hasInput()) for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition))) {
				if (hasInput()) break;
				takeOne(item);
			}
		}

		if (!CraftingPlateRecipeManager.tick(level, worldPosition, getInput(), realInventory.getHandler(), this::suckMana)) {
			// The mana in the item changes all the time, so players only get it now and then.
			if (!level.isClientSide && hasInput() && suckingCooldown > 0 && level.getGameTime() % 20 == 0) markDirty();
			return;
		}
		ItemStack done = input.getHandler().extractItem(0, 1, false);
		if (!done.isEmpty()) {
			output.getHandler().setStackInSlot(0, done);
			for (int i = 0; i < realInventory.getHandler().getSlots(); i++)
				if (!realInventory.getHandler().getStackInSlot(i).isEmpty()) realInventory.getHandler().setStackInSlot(i, ItemStack.EMPTY);
		}
		markDirty();
	}

	private void takeOne(ItemEntity entity) {
		ItemStack one = entity.getItem().copyWithCount(1);
		if (one.isEmpty()) return;
		ItemStack left;
		if (!CraftingPlateRecipeManager.doesRecipeExistForItem(one)) left = ItemHandlerHelper.insertItem(realInventory.getHandler(), one, false);
		else if (!isInventoryEmpty() && !hasOutput()) left = input.getHandler().insertItem(0, one, false);
		else return;
		if (left.isEmpty()) entity.setItem(entity.getItem().copyWithCount(entity.getItem().getCount() - 1));
	}

	public ItemStack getInput() {
		return input.getHandler().getStackInSlot(0);
	}

	public boolean hasInput() {
		return !getInput().isEmpty();
	}

	public ItemStack getOutput() {
		return output.getHandler().getStackInSlot(0);
	}

	public boolean hasOutput() {
		return !getOutput().isEmpty();
	}

	public boolean isInventoryEmpty() {
		for (int i = 0; i < realInventory.getHandler().getSlots(); i++)
			if (!realInventory.getHandler().getStackInSlot(i).isEmpty()) return false;
		return true;
	}

	/** For hoppers and pipes: what goes in lands where a player would put it, and only finished items come out. */
	public final IItemHandler automation = new IItemHandler() {
		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return getOutput();
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!CraftingPlateRecipeManager.doesRecipeExistForItem(stack)) return hasInput() ? stack : ItemHandlerHelper.insertItem(realInventory.getHandler(), stack, simulate);
			return isInventoryEmpty() || hasOutput() ? stack : input.getHandler().insertItem(0, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return output.getHandler().extractItem(0, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return true;
		}
	};
}

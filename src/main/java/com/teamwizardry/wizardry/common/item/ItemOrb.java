package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.capability.player.mana.ManaData;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.item.IManaCell;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.init.ModDataComponents;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;
import java.util.function.BiFunction;

/** A glass orb that stores mana. Variant 1 is one with mana in it. */
public class ItemOrb extends ItemMod implements IManaCell, IItemColorProvider {
	public ItemOrb() {
		super("orb", new Properties().component(ModDataComponents.MANA, ManaData.empty(100, 100)), "glass_orb", "mana_orb");
	}

	/** How full it looks, in steps of a tenth. */
	public static float getFill(ItemStack stack) {
		double max = ManaManager.getMaxMana(stack);
		return max <= 0 ? 0 : (int) (10 * ManaManager.getMana(stack) / max) / 10f;
	}

	public static ItemStack full(int count) {
		ItemStack stack = stack(ModItems.ORB, count, 1);
		ManaManager.forObject(stack).setMana(ManaManager.getMaxMana(stack)).close();
		return stack;
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		if (entity.level().isClientSide) return false;
		Block block = entity.level().getBlockState(entity.blockPosition()).getBlock();
		boolean empty = ManaManager.isManaEmpty(stack);
		boolean dipped = empty ? block == ModFluids.NACRE.getActualBlock() : block == ModFluids.MANA.getActualBlock() && !ManaManager.isManaFull(stack);
		if (!dipped && getVariant(stack) == (empty ? 0 : 1)) return false;
		ItemStack changed = stack.copy();
		if (ManaManager.isManaEmpty(stack)) {
			if (block == ModFluids.NACRE.getActualBlock()) changed = new ItemStack(ModItems.PEARL_NACRE, stack.getCount());
		} else if (block == ModFluids.MANA.getActualBlock()) {
			ManaManager.forObject(changed).setMana(ManaManager.getMaxMana(changed)).close();
		}
		if (changed.is(this)) onUpdate(changed, entity.level(), null, 0, false);
		if (!ItemStack.matches(stack, changed)) entity.setItem(changed);
		return false;
	}

	@Override
	public void onUpdate(ItemStack stack, Level world, @Nullable Entity entity, int slot, boolean selected) {
		if (!stack.is(this)) return;
		int variant = ManaManager.isManaEmpty(stack) ? 0 : 1;
		if (getVariant(stack) != variant) setVariant(stack, variant);
	}

	@Override
	public String getDescriptionId(ItemStack stack) {
		return super.getDescriptionId(stack) + ".fill." + (int) (getFill(stack) * 100);
	}

	@Override
	public void getSubItems(List<ItemStack> stacks) {
		stacks.add(new ItemStack(this));
		for (int i = 1; i < 10; i++) {
			ItemStack stack = stack(this, 1, 1);
			ManaManager.forObject(stack).setMana(ManaManager.getMaxMana(stack) * i / 10.0).close();
			stacks.add(stack);
		}
		stacks.add(full(1));
	}

	@Override
	public BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		return (stack, tintIndex) -> tintIndex == 0 && getVariant(stack) == 1 ? Color.CYAN.getRGB() : 0xFFFFFF;
	}
}

package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaData;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.item.IPotionEffectExplodable;
import com.teamwizardry.wizardry.api.item.ISpellInfusable;
import com.teamwizardry.wizardry.api.item.SpellTooltip;
import com.teamwizardry.wizardry.init.ModDataComponents;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;

public class NacrePearlSpell extends ItemMod implements ISpellInfusable, IPotionEffectExplodable, INacreProduct {
	public NacrePearlSpell() {
		super("nacre_pearl", new Properties().stacksTo(1).rarity(Rarity.UNCOMMON).component(ModDataComponents.MANA, ManaData.empty(300, 300)));
	}

	@Override
	public void onUpdate(ItemStack stack, Level world, @Nullable Entity entity, int slot, boolean selected) {
		colorableOnUpdate(stack, world);
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		colorableOnEntityItemUpdate(entity);
		return false;
	}

	private String getNameType(ItemStack stack) {
		float quality = getQuality(stack);
		return quality > 1 ? "ancient" : quality == 1 ? "apex" : quality > 0.8 ? "potent" : quality > 0.6 ? "decent" : quality > 0.4 ? "flawed" : quality > 0.2 ? "drained" : "wasted";
	}

	@Override
	public String getDescriptionId(ItemStack stack) {
		return NBTHelper.hasNBT(stack) ? getDescriptionId() + "." + getNameType(stack) : getDescriptionId();
	}

	@Nullable
	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		return SpellTooltip.name(stack);
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		SpellTooltip.add(stack, this, tooltip);
	}

	@Override
	public void getSubItems(List<ItemStack> stacks) {
		stacks.add(new ItemStack(this));
		ItemStack ancient = new ItemStack(this);
		NBTHelper.setFloat(ancient, NBTConstants.NBT.PURITY_OVERRIDE, 2);
		stacks.add(ancient);
	}
}

package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItem;
import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItemRegistry;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;

/** A halo gives its wearer the mana to cast spells. Worn on the head or in a Curios slot. */
public class ItemHalo extends ItemMod implements Equipable {
	private final Kind kind;

	public ItemHalo(String name, Rarity rarity, Kind kind) {
		super(name, new Properties().stacksTo(1).rarity(rarity));
		this.kind = kind;
	}

	private double bufferSize() {
		return switch (kind) {
			case FAKE -> ConfigValues.crudeHaloBufferSize;
			case REAL -> ConfigValues.realHaloBufferSize;
			case CREATIVE -> ConfigValues.creativeHaloBufferSize;
		};
	}

	public void wornTick(LivingEntity wearer) {
		try (ManaManager.CapManagerBuilder mana = ManaManager.forObject(wearer)) {
			mana.setMaxMana(bufferSize());
			mana.setMaxBurnout(bufferSize());
			if (kind == Kind.CREATIVE) {
				mana.setMana(bufferSize());
				mana.setBurnout(0);
			} else {
				mana.removeBurnout(mana.getMaxBurnout() * ConfigValues.haloGenSpeed * 2);
				if (kind == Kind.REAL) mana.addMana(mana.getMaxMana() * ConfigValues.haloGenSpeed);
			}
		}
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.HEAD;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
		return swapWithEquipmentSlot(this, world, player, hand);
	}

	@Override
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		super.addInformation(stack, world, tooltip, flag);
		tooltip.add(ChatFormatting.YELLOW + "Maximum Mana: " + bufferSize());
		ListTag slots = NBTHelper.getList(stack, "slots", Tag.TAG_STRING);
		if (slots == null) return;
		for (int i = 0; i < slots.size(); i++) {
			HaloInfusionItem infusion = HaloInfusionItemRegistry.getItemFromName(slots.getString(i));
			if (infusion != HaloInfusionItemRegistry.EMPTY) tooltip.add(ChatFormatting.GOLD + "- " + infusion.getStack().getHoverName().getString());
		}
	}

	public enum Kind {
		FAKE, REAL, CREATIVE
	}
}

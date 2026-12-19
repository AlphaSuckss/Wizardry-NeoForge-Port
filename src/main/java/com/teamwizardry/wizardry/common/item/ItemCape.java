package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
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
import java.util.UUID;

/** Makes spells cheaper the longer it has been worn. Worn on the chest or in a Curios slot. */
public class ItemCape extends ItemMod implements Equipable {
	/** Ticks of wear at which the cape stops getting better. */
	private static final int MAX_AGE = 1000000;

	public ItemCape() {
		super("cape", new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}

	public void wornTick(ItemStack stack, LivingEntity wearer) {
		// Aged once a second, so that the stack is not sent to the client every tick.
		if (wearer.tickCount % 20 == 0) {
			int age = NBTHelper.getInt(stack, "maxTick", 0);
			if (age < MAX_AGE) NBTHelper.setInt(stack, "maxTick", Math.min(MAX_AGE, age + 20));
		}
		if (!NBTHelper.hasNBTEntry(stack, "uuid")) NBTHelper.setUUID(stack, "uuid", UUID.randomUUID());
	}

	/** What spell costs are multiplied by, from 1 down to 0.25. */
	public static float getCostMultiplier(LivingEntity caster) {
		ItemStack stack = BaublesSupport.getCape(caster);
		return stack.isEmpty() ? 1 : Mth.clamp(1 - NBTHelper.getInt(stack, "maxTick", 0) / (float) MAX_AGE, 0.25f, 1);
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
		return swapWithEquipmentSlot(this, world, player, hand);
	}

	@Override
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		double age = NBTHelper.getInt(stack, "maxTick", 0) / (double) MAX_AGE;
		tooltip.add(ChatFormatting.GRAY + "Spell Cost Reduction: ");
		tooltip.add(ChatFormatting.YELLOW.toString() + Math.round(Mth.clamp(age, 0, 0.75) * 100.0) + "%");
	}
}

package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.property.Properties;

import java.util.function.BiFunction;

public class ItemFairyImbuedApple extends ItemMod implements IItemColorProvider {
	public ItemFairyImbuedApple() {
		super("fairy_imbued_apple", new Properties().rarity(Rarity.UNCOMMON).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
				.food(new FoodProperties.Builder().nutrition(10).saturationModifier(1).alwaysEdible()
						.effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * 20, 0, false, true), 1)
						.effect(() -> new MobEffectInstance(MobEffects.JUMP, 60 * 20, 1, false, true), 1)
						.effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 0, false, true), 1)
						.effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 3 * 20, 3, false, true), 1)
						.build()));
	}

	@Override
	public BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		return (stack, tintIndex) -> NBTHelper.getInt(stack, NBTConstants.NBT.FAIRY_COLOR, 0xFFFFFF);
	}
}

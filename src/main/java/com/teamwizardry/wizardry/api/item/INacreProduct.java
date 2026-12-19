package com.teamwizardry.wizardry.api.item;

import com.teamwizardry.wizardry.api.NBTConstants.NBT;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.function.BiFunction;

/**
 * Implement this to make your item change it's color light nacre products.
 * Nacre Pearls use this.
 */
public interface INacreProduct extends IItemColorProvider {

	float curveConst = 0.75F / (1.0F - 1 / (float) Math.E);

	default void colorableOnUpdate(ItemStack stack, Level world) {
		if (!world.isClientSide) {
			if (!NBTHelper.hasNBTEntry(stack, NBT.RAND))
				NBTHelper.setFloat(stack, NBT.RAND, (world.getGameTime() / 140f) % 140f);

			if (!NBTHelper.hasNBTEntry(stack, NBT.PURITY)) {
				NBTHelper.setInt(stack, NBT.PURITY, NBT.NACRE_PURITY_CONVERSION);
				NBTHelper.setFloat(stack, NBT.PURITY_OVERRIDE, 1f);
			}

			if (!NBTHelper.getBoolean(stack, NBT.COMPLETE, false))
				NBTHelper.setBoolean(stack, NBT.COMPLETE, true);
		}
	}

	default void colorableOnEntityItemUpdate(ItemEntity entityItem) {
		if (entityItem.level().isClientSide) return;
		ItemStack stack = entityItem.getItem();

		if (!NBTHelper.hasNBTEntry(stack, NBT.RAND))
			NBTHelper.setFloat(stack, NBT.RAND, entityItem.level().random.nextFloat());

		BlockState state = entityItem.level().getBlockState(entityItem.blockPosition());

		if (state.getBlock() == ModFluids.NACRE.getActualBlock() && !NBTHelper.getBoolean(stack, NBT.COMPLETE, false)) {
			int purity = NBTHelper.getInt(stack, NBT.PURITY, 0);
			purity = Math.min(purity + 1, NBT.NACRE_PURITY_CONVERSION * 2);
			NBTHelper.setInt(stack, NBT.PURITY, purity);
		} else if (NBTHelper.getInt(stack, NBT.PURITY, 0) > 0)
			NBTHelper.setBoolean(stack, NBT.COMPLETE, true);
	}

	default float getQuality(ItemStack stack) {
		if (!NBTHelper.hasNBT(stack))
			return 1f;
		float override = NBTHelper.getFloat(stack, NBT.PURITY_OVERRIDE, -1f);
		if (override > 0)
			return override;

		float timeConstant = NBT.NACRE_PURITY_CONVERSION;
		int purity = NBTHelper.getInt(stack, NBT.PURITY, NBT.NACRE_PURITY_CONVERSION);
		if (purity > NBT.NACRE_PURITY_CONVERSION + 1)
			return Math.max(0, 2f - purity / timeConstant);
		else if (purity < NBT.NACRE_PURITY_CONVERSION - 1)
			return Math.max(0, purity / timeConstant);
		else
			return 1f;
	}

	@Nullable
	@Override
	@OnlyIn(Dist.CLIENT)
	default BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		return (stack, tintIndex) -> {
			//float hue = NBTHelper.getFloat(stack, "hue", 0);
			//float sat = NBTHelper.getFloat(stack, "saturation", 0);
			//float pow = Math.min(1f, Math.max(0f, getQuality(stack)));

			//float saturation = curveConst * (1 - (float) Math.pow(Math.E, -pow)) * sat;

			if (tintIndex != 0) return 0xFFFFFF;
			float rand = NBTHelper.getFloat(stack, NBT.RAND, -1);
			float hue = rand < 0 ? (Minecraft.getInstance().level.getGameTime() / 140f) % 140f : rand;
			float pow = Math.min(1f, Math.max(0f, getQuality(stack)));

			float saturation = curveConst * (1 - (float) Math.pow(Math.E, -pow));

			return Color.HSBtoRGB(hue, saturation, 1f);
		};
	}

	interface INacreDecayProduct extends INacreProduct {
		double decayCurveDelimiter = 1 / 6.0;

		@Nullable
		@Override
		@OnlyIn(Dist.CLIENT)
		default BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
			return (stack, tintIndex) -> {
				if (tintIndex != 0) return 0xFFFFFF;
				if (!NBTHelper.hasNBT(stack))
					return Color.HSBtoRGB(Mth.sin(Minecraft.getInstance().level.getGameTime() / 140f), 0.75f, 1f);

				long lastCast = NBTHelper.getLong(stack, NBT.LAST_CAST, -1);
				int decayCooldown = NBTHelper.getInt(stack, NBT.LAST_COOLDOWN, -1);
				long tick = Minecraft.getInstance().level.getGameTime();
				long timeSinceCooldown = tick - lastCast;
				float decayStage = decayCooldown > 0 && timeSinceCooldown >= 0 ? ((float) timeSinceCooldown) / decayCooldown : 1f;


				float rand = NBTHelper.getFloat(stack, NBT.RAND, -1);
				float hue = rand < 0 ? (tick / 140f) % 140f : rand;
				float pow = Math.min(1f, Math.max(0f, getQuality(stack)));

				double decaySaturation = (lastCast == -1 || decayCooldown <= 0 || decayStage >= 1f) ? 1f :
						(decayStage < decayCurveDelimiter) ? Math.pow(Math.E, -15 * decayStage) : Math.pow(Math.E, 3 * decayStage - 3);

				float saturation = curveConst * (1 - (float) Math.pow(Math.E, -pow)) * (float) decaySaturation;

				return Color.HSBtoRGB(hue, saturation, 1f);
			};
		}
	}
}

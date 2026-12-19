package com.teamwizardry.wizardry.common.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.network.chat.Component;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.common.core.DamageSourceMana;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class ItemSyringe extends ItemMod {
	public static final int EMPTY = 0;
	public static final int MANA = 1;
	public static final int STEROID = 2;
	public static final int BLOOD = 3;

	public ItemSyringe() {
		super("syringe", new Properties().stacksTo(1), "syringe", "syringe_mana", "syringe_steroid", "syringe_blood");
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (getVariant(stack) == BLOOD) return InteractionResultHolder.fail(stack);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return getVariant(stack) != BLOOD ? UseAnim.BOW : UseAnim.NONE;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 10;
	}

	@Override
	public void onUsingTick(ItemStack stack, LivingEntity entity, int remaining) {
		if (!(entity instanceof Player player) || player.level().isClientSide || remaining > 1) return;
		player.swing(player.getUsedItemHand(), true);
		player.getCooldowns().addCooldown(this, 30);
		switch (getVariant(stack)) {
			case STEROID -> {
				player.addEffect(new MobEffectInstance(ModPotions.STEROID, 500, 0, true, false));
				setVariant(stack, EMPTY);
			}
			case MANA -> {
				ManaManager.forObject(player).addMana(ManaManager.getMaxMana(player)).close();
				player.hurt(DamageSourceMana.of(player.level()), 2);
				setVariant(stack, EMPTY);
			}
			case EMPTY -> {
				BlockHitResult hit = getPlayerPOVHitResult(player.level(), player, ClipContext.Fluid.SOURCE_ONLY);
				if (hit.getType() == HitResult.Type.BLOCK && player.level().mayInteract(player, hit.getBlockPos())
						&& player.level().getFluidState(hit.getBlockPos()).is(ModFluids.MANA.source)) setVariant(stack, MANA);
			}
			default -> {
			}
		}
	}

	/** The filled ones are rarer. */
	@Override
	public Component getName(ItemStack stack) {
		Component name = super.getName(stack);
		return switch (getVariant(stack)) {
			case MANA -> name.copy().withStyle(Rarity.UNCOMMON.getStyleModifier());
			case STEROID -> name.copy().withStyle(Rarity.RARE.getStyleModifier());
			default -> name;
		};
	}

	@Override
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		super.addInformation(stack, world, tooltip, flag);
		if (getVariant(stack) != BLOOD || !NBTHelper.hasNBT(stack)) return;
		UUID id = NBTHelper.getUniqueId(NBTHelper.getNBT(stack), "uuid");
		Player donor = id == null || world == null ? null : world.getPlayerByUUID(id);
		if (donor != null) tooltip.add(donor.getName().getString());
		String entity = NBTHelper.getString(stack, "entity");
		if (entity != null) tooltip.add(entity);
	}
}

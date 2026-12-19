package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.capability.player.miscdata.IMiscCapability;
import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.init.ModCapabilities;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.property.Properties;

import java.util.UUID;

/** Sends dulled fairies somewhere, aims them, or links them to each other. */
public class ItemFairyBell extends ItemMod {
	public ItemFairyBell() {
		super("fairy_bell", new Properties().stacksTo(1));
	}

	private static boolean isMovingMode(ItemStack stack) {
		return NBTHelper.getBoolean(stack, "moving_mode", true);
	}

	private static void ring(Player player, SoundSource source, float pitch) {
		player.level().playSound(null, player.blockPosition(), ModSounds.TINY_BELL, source, 1, pitch);
	}

	private static void tell(Player player, String status) {
		player.displayClientMessage(Component.translatable("item.wizardry.fairy_bell.status." + status), true);
	}

	@Override
	public boolean itemInteractionForEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (player.isShiftKeyDown() || !(target instanceof EntityFairy fairy)) return false;
		FairyData data = fairy.getDataFairy();
		if (data == null || !data.isDepressed) return false;
		if (player.level().isClientSide) return true;

		IMiscCapability cap = player.getData(ModCapabilities.MISC);
		UUID selected = cap.getSelectedFairyUUID();
		if (fairy.getUUID().equals(selected)) {
			cap.setSelectedFairy(null);
			ring(player, SoundSource.NEUTRAL, 0.25f);
			tell(player, "deselected");
		} else if (selected != null) {
			EntityFairy other = cap.getSelectedFairyEntity(player.level());
			if (other != null) {
				other.setChainedFairy(fairy.getUUID());
				fairy.setChainedFairy(selected);
				tell(player, "linked_to_fairy");
			}
			cap.setSelectedFairy(null);
		} else {
			cap.setSelectedFairy(fairy.getUUID());
			ring(player, SoundSource.NEUTRAL, isMovingMode(stack) ? 1.25f : 0.75f);
			tell(player, isMovingMode(stack) ? "fairy_moving" : "fairy_aiming");
		}
		cap.dataChanged(player);
		return true;
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		return LibrarianLib.PROXY.translate(isMovingMode(stack) ? "item.wizardry.fairy_bell_moving_mode" : "item.wizardry.fairy_bell_aiming_mode");
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
		if (!world.isClientSide) {
			NBTHelper.setBoolean(stack, "moving_mode", !isMovingMode(stack));
			IMiscCapability cap = player.getData(ModCapabilities.MISC);
			cap.setSelectedFairy(null);
			cap.dataChanged(player);
		}
		return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
	}

	@Override
	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ) {
		if (player.isShiftKeyDown()) return InteractionResult.PASS;
		if (world.isClientSide) return InteractionResult.SUCCESS;
		IMiscCapability cap = player.getData(ModCapabilities.MISC);
		EntityFairy fairy = cap.getSelectedFairyEntity(world);
		if (fairy == null) return InteractionResult.PASS;
		cap.setSelectedFairy(null);
		cap.dataChanged(player);

		if (isMovingMode(player.getItemInHand(hand))) {
			fairy.targetPos = pos.relative(facing);
			fairy.setLookTarget(null);
			ring(player, SoundSource.NEUTRAL, 1.25f);
		} else {
			double reach = ConfigValues.fairyReach;
			Vec3 offset = Vec3.atLowerCornerOf(pos).add(hitX, hitY, hitZ).subtract(fairy.position());
			fairy.setLookTarget(new Vec3(Mth.clamp(offset.x, -reach, reach), Mth.clamp(offset.y, -reach, reach), Mth.clamp(offset.z, -reach, reach)));
			ring(player, SoundSource.NEUTRAL, 0.75f);
		}
		return InteractionResult.SUCCESS;
	}
}

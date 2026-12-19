package com.teamwizardry.wizardry.api.item;

import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.IOverrideCooldown;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.common.network.PacketSyncCooldown;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public interface ICooldownSpellCaster {

	default void setCooldown(Level world, @Nullable Player player, @Nullable InteractionHand hand, ItemStack stack, SpellData data) {
		int maxCooldown = 0;

		List<SpellRing> rings = SpellUtils.getAllSpellRings(stack);

		for (SpellRing ring : rings) {
			if (ring.isContinuous()) return;

			if (ring.getModule() != null && ring.getModule().getModuleClass() instanceof IOverrideCooldown) {

				maxCooldown = ring.getCooldownTime(world, data);
				break;
			}
			if (ring.getCooldownTime() > maxCooldown)
				maxCooldown = ring.getCooldownTime();
		}

		if (maxCooldown <= 0) return;

		if (player != null && hand != null) {
			player.stopUsingItem();
			player.swing(hand);
			if (!world.isClientSide)
				if (hand == InteractionHand.MAIN_HAND)
					PacketHandler.NETWORK.sendTo(new PacketSyncCooldown(true, false), (ServerPlayer) player);
				else PacketHandler.NETWORK.sendTo(new PacketSyncCooldown(false, true), (ServerPlayer) player);
		}

		NBTHelper.setInt(stack, NBTConstants.NBT.LAST_COOLDOWN, maxCooldown);
		NBTHelper.setLong(stack, NBTConstants.NBT.LAST_CAST, world.getGameTime());
	}

	default boolean isCoolingDown(Level world, ItemStack stack) {
		int lastCooldown = NBTHelper.getInt(stack, NBTConstants.NBT.LAST_COOLDOWN, 0);
		long lastCast = NBTHelper.getLong(stack, NBTConstants.NBT.LAST_CAST, 0);
		long currentCast = world.getGameTime();

		long sub = currentCast - lastCast;
		// It is below zero when the item was used in a world that is older than this one.
		return sub >= 0 && sub <= lastCooldown;
	}
}

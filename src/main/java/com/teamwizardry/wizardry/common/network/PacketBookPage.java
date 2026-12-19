package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Turns the pages of the spell in the book that the player holds. */
public class PacketBookPage extends PacketBase {
	private static final int ITEMS_PER_PAGE = 27;

	@Save
	public boolean forward;

	public PacketBookPage() {
	}

	public PacketBookPage(boolean forward) {
		this.forward = forward;
	}

	/** @return whether the player holds a book with a spell */
	public static boolean turn(Player player, boolean forward) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.BOOK) || !NBTHelper.getBoolean(stack, "has_spell", false)) continue;
			ListTag modules = NBTHelper.getList(stack, NBTConstants.NBT.SPELL, Tag.TAG_STRING);
			int items = modules == null ? 0 : SpellUtils.getSpellItems(SpellUtils.deserializeModuleList(modules)).size();
			int last = Math.max(0, (items - 1) / ITEMS_PER_PAGE);
			NBTHelper.setInt(stack, "page", Mth.clamp(NBTHelper.getInt(stack, "page", 0) + (forward ? 1 : -1), 0, last));
			return true;
		}
		return false;
	}

	@Override
	public void handle(MessageContext ctx) {
		turn(ctx.getServerHandler().player(), forward);
	}
}

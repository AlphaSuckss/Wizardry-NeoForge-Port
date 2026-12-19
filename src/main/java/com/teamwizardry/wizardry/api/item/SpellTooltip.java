package com.teamwizardry.wizardry.api.item;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.utilities.client.TooltipHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

/** The name and tooltip that spell pearls and staffs share. */
public final class SpellTooltip {
	private SpellTooltip() {
	}

	/** The names of the spells on a stack, or null when it has none. */
	@Nullable
	public static String name(ItemStack stack) {
		if (!NBTHelper.hasNBTEntry(stack, NBTConstants.NBT.SPELL)) return null;
		List<SpellRing> chains = SpellUtils.getSpellChains(stack);
		return chains.isEmpty() ? null : chains.stream().map(SpellRing::toString).collect(Collectors.joining(" / "));
	}

	public static void add(ItemStack stack, INacreProduct product, List<String> tooltip) {
		if (!NBTHelper.hasNBT(stack)) return;
		List<SpellRing> rings = SpellUtils.getSpellChains(stack);
		boolean shift = Screen.hasShiftDown();
		for (int chain = 0; chain < rings.size(); chain++) {
			if (chain > 0) tooltip.add("");
			int depth = 0;
			for (SpellRing ring = rings.get(chain); ring != null; ring = ring.getChildRing(), depth++) {
				tooltip.add("-".repeat(depth) + "> " + ChatFormatting.GRAY + ring.getModuleReadableName() + " - "
						+ ChatFormatting.BLUE + Math.round(ring.getManaDrain(null) * ring.getManaMultiplier())
						+ ChatFormatting.GRAY + "/" + ChatFormatting.RED + Math.round(ring.getBurnoutFill(null) * ring.getBurnoutMultiplier()));
				if (shift) for (String key : ring.getInformationTag().getAllKeys())
					tooltip.add(" ".repeat(depth + 1) + " | " + ChatFormatting.DARK_GRAY + key + " x" + (int) ring.getInformationTag().getDouble(key));
			}
		}
		if (!rings.isEmpty()) {
			if (!shift) TooltipHelper.addToTooltip(tooltip, "wizardry.misc.sneak_expanded");
			return;
		}

		float quality = product.getQuality(stack);
		if (NBTHelper.getFloat(stack, NBTConstants.NBT.PURITY_OVERRIDE, -1) < 0) {
			boolean over = NBTHelper.getInt(stack, NBTConstants.NBT.PURITY, 0) > NBTConstants.NBT.NACRE_PURITY_CONVERSION;
			addLines(tooltip, stack, quality >= 1 ? "perfect" : quality >= 5 / 6.0 ? over ? "over_near" : "under_near" : over ? "overdone" : "underdone");
		} else if (quality > 1) addLines(tooltip, stack, "ancient");
	}

	private static void addLines(List<String> tooltip, ItemStack stack, String kind) {
		String key = stack.getItem().getDescriptionId() + "." + kind + ".desc";
		String first = LibrarianLib.PROXY.canTranslate(key) ? key : key + "0";
		if (!LibrarianLib.PROXY.canTranslate(first)) return;
		TooltipHelper.addToTooltip(tooltip, first);
		for (int i = 1; LibrarianLib.PROXY.canTranslate(key + i); i++) TooltipHelper.addToTooltip(tooltip, key + i);
	}
}

package com.teamwizardry.wizardry.lib.features.utilities.client;

import com.teamwizardry.wizardry.lib.core.LibrarianLib;

import java.util.List;

public final class TooltipHelper {
	private TooltipHelper() {
	}

	public static void addToTooltip(List<String> tooltip, String key, Object... format) {
		tooltip.add(local(key, format).replace('&', '\u00a7'));
	}

	/** Turns styled text into a string with the old colour codes. */
	public static String toLegacy(net.minecraft.network.chat.Component text) {
		StringBuilder result = new StringBuilder();
		text.visit((style, part) -> {
			if (style.getColor() != null) for (net.minecraft.ChatFormatting format : net.minecraft.ChatFormatting.values())
				if (format.isColor() && format.getColor() == style.getColor().getValue()) result.append(format);
			if (style.isBold()) result.append(net.minecraft.ChatFormatting.BOLD);
			if (style.isItalic()) result.append(net.minecraft.ChatFormatting.ITALIC);
			result.append(part).append(net.minecraft.ChatFormatting.RESET);
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
		return result.toString();
	}

	public static String local(String key, Object... format) {
		return LibrarianLib.PROXY.translate(key, format);
	}
}

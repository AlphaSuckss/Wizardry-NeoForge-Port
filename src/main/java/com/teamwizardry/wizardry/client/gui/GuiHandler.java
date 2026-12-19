package com.teamwizardry.wizardry.client.gui;

import com.teamwizardry.wizardry.client.gui.book.GuiBook;
import com.teamwizardry.wizardry.client.gui.pearlswap.GuiPearlSwap;
import com.teamwizardry.wizardry.client.gui.worktable.WorktableGui;
import com.teamwizardry.wizardry.common.item.ItemBook;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

/** Opens Wizardry's screens. Safe to call from common code, but only on the client. */
public final class GuiHandler {
	private GuiHandler() {
	}

	public static void openWorktable(BlockPos pos) {
		ClientRunnable.run(() -> Opener.worktable(pos));
	}

	public static void openPearlSwap() {
		ClientRunnable.run(() -> Opener.pearlSwap());
	}

	public static void openBook(ItemStack stack) {
		ClientRunnable.run(() -> Opener.book(stack));
	}

	private static final class Opener {
		private static void worktable(BlockPos pos) {
			Minecraft.getInstance().setScreen(new WorktableGui(pos));
		}

		private static void pearlSwap() {
			Minecraft.getInstance().setScreen(new GuiPearlSwap());
		}

		private static void book(ItemStack stack) {
			Minecraft.getInstance().setScreen(new GuiBook(stack));
		}
	}
}

package com.teamwizardry.wizardry.client.gui.book;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.network.PacketBookPage;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/** Sneaking and scrolling turns the pages of the spell in the book. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class BookScroll {
	private BookScroll() {
	}

	@SubscribeEvent
	public static void onScroll(InputEvent.MouseScrollingEvent event) {
		Player player = Minecraft.getInstance().player;
		if (player == null || !player.isShiftKeyDown() || event.getScrollDeltaY() == 0) return;
		boolean forward = event.getScrollDeltaY() > 0;
		if (!PacketBookPage.turn(player, forward)) return;
		PacketHandler.NETWORK.sendToServer(new PacketBookPage(forward));
		event.setCanceled(true);
	}
}

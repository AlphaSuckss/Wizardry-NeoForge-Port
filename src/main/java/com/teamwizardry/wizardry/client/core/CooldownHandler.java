package com.teamwizardry.wizardry.client.core;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Skips the lowering and raising of the hand when a staff changes after a spell. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class CooldownHandler {
	private static boolean resetMain = false, resetOff = false;

	private CooldownHandler() {
	}

	@SubscribeEvent
	public static void clientTick(ClientTickEvent.Pre event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		ItemInHandRenderer renderer = mc.getEntityRenderDispatcher().getItemInHandRenderer();
		if (resetMain) {
			mc.player.attackStrengthTicker = 1000;
			renderer.mainHandItem = mc.player.getMainHandItem();
			resetMain = false;
		}
		if (resetOff) {
			renderer.offHandItem = mc.player.getOffhandItem();
			resetOff = false;
		}
	}

	public static void setResetOff(boolean value) {
		resetOff = value;
	}

	public static void setResetMain(boolean value) {
		resetMain = value;
	}
}

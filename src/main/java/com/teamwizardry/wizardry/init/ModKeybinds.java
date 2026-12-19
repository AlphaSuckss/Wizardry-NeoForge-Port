package com.teamwizardry.wizardry.init;

import org.lwjgl.glfw.GLFW;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.client.gui.GuiHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class ModKeybinds {
	private static final KeyMapping PEARL_SWAPPING = new KeyMapping("key.pearl_swapping.desc", GLFW.GLFW_KEY_C, Wizardry.MODNAME);

	private ModKeybinds() {
	}

	@SubscribeEvent
	public static void onTick(ClientTickEvent.Post event) {
		Player player = Minecraft.getInstance().player;
		while (PEARL_SWAPPING.consumeClick())
			if (player != null && player.getMainHandItem().getItem() instanceof IPearlSwappable && !BaublesSupport.getPearlBelt(player).isEmpty()) GuiHandler.openPearlSwap();
	}

	@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class Registration {
		@SubscribeEvent
		public static void register(RegisterKeyMappingsEvent event) {
			event.register(PEARL_SWAPPING);
		}
	}
}

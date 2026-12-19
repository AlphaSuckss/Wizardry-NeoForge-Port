package com.teamwizardry.wizardry.lib.core.client;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class ClientTickHandler {
	private static int ticks;
	private static int ticksInGame;

	private ClientTickHandler() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (Minecraft.getInstance().isPaused()) return;
		ticks++;
		ticksInGame++;
	}

	public static int getTicks() {
		return ticks;
	}

	public static int getTicksInGame() {
		return ticksInGame;
	}

	public static float getPartialTicks() {
		return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
	}

	public static double interpPartialTicks(double previous, double value) {
		return previous + (value - previous) * getPartialTicks();
	}

	public static float interpPartialTicks(float previous, float value) {
		return previous + (value - previous) * getPartialTicks();
	}

	public static Vec3 interpPartialTicks(Vec3 previous, Vec3 value) {
		return previous.lerp(value, getPartialTicks());
	}
}

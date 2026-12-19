package com.teamwizardry.wizardry.common.module.effects.vanish;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.network.PacketSyncVanish;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Who cannot be seen. The server counts the ticks and tells the clients who it is. In singleplayer both run in the same game. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class VanishTracker {

	private static final Map<UUID, Integer> SERVER = new HashMap<>();
	private static volatile Set<UUID> client = Set.of();
	private static boolean changed;

	public static void vanish(Entity entity, int time) {
		if (SERVER.merge(entity.getUUID(), time, Math::max) == time) changed = true;
	}

	/** Called on the client. */
	public static void setVanished(Collection<UUID> entities) {
		client = Set.copyOf(entities);
	}

	public static boolean isVanished(Entity entity) {
		return entity.level().isClientSide ? client.contains(entity.getUUID()) : !SERVER.isEmpty() && SERVER.containsKey(entity.getUUID());
	}

	@SubscribeEvent
	public static void vanishTicker(ServerTickEvent.Post event) {
		if (SERVER.isEmpty() && !changed) return;
		changed |= SERVER.entrySet().removeIf(entry -> {
			if (entry.getValue() > 0) {
				entry.setValue(entry.getValue() - 1);
				return false;
			}
			for (ServerLevel world : event.getServer().getAllLevels()) {
				Entity entity = world.getEntity(entry.getKey());
				if (entity != null) world.playSound(null, entity.blockPosition(), ModSounds.ETHEREAL_PASS_BY, SoundSource.NEUTRAL, 0.5f, 1);
			}
			return true;
		});
		if (!changed) return;
		changed = false;
		PacketHandler.NETWORK.sendToAll(new PacketSyncVanish(SERVER.keySet()));
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) PacketHandler.NETWORK.sendTo(new PacketSyncVanish(SERVER.keySet()), player);
	}

	@SubscribeEvent
	public static void onStop(ServerStoppedEvent event) {
		SERVER.clear();
		changed = false;
	}

	@SubscribeEvent
	public static void ai(LivingChangeTargetEvent event) {
		LivingEntity target = event.getNewAboutToBeSetTarget();
		if (target != null && isVanished(target)) event.setNewAboutToBeSetTarget(null);
	}

	@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
	public static class Client {
		@SubscribeEvent
		public static void renderHand(RenderHandEvent event) {
			if (Minecraft.getInstance().player != null && isVanished(Minecraft.getInstance().player)) event.setCanceled(true);
		}

		@SubscribeEvent
		public static void renderEntity(RenderLivingEvent.Pre<?, ?> event) {
			if (isVanished(event.getEntity())) event.setCanceled(true);
		}
	}
}

package com.teamwizardry.wizardry.common.module.effects.bounce;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = Wizardry.MODID)
public class BounceManager {

	public static final BounceManager INSTANCE = new BounceManager();

	/** For each level: the blocks that bounce, and the game time when they stop. In singleplayer the client and the server have their own levels here. */
	private final Map<Level, Map<BlockPos, Long>> blocks = Collections.synchronizedMap(new WeakHashMap<>());

	private BounceManager() {
	}

	@SubscribeEvent
	public static void onFall(LivingFallEvent event) {
		if (event.getDistance() <= 0.5 || !INSTANCE.shouldBounce(event.getEntity())) return;
		event.setDamageMultiplier(0);
		bounce(event.getEntity());
		if (!event.getEntity().level().isClientSide) event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onFlyableFall(PlayerFlyableFallEvent event) {
		if (event.getDistance() > 0.5 && INSTANCE.shouldBounce(event.getEntity())) bounce(event.getEntity());
	}

	private static void bounce(LivingEntity entity) {
		entity.fallDistance = 0;
		if (entity.level().isClientSide && entity instanceof Player player) {
			Vec3 motion = entity.getDeltaMovement();
			entity.setDeltaMovement(motion.x / 0.95, motion.y * -0.9, motion.z / 0.95);
			entity.hasImpulse = true;
			entity.setOnGround(false);
			PacketHandler.NETWORK.sendToServer(new PacketBounce());
			BounceHandler.addBounceHandler(player, entity.getDeltaMovement().y);
		}
		entity.playSound(SoundEvents.SLIME_SQUISH, 1f, 1f);
	}

	private boolean shouldBounce(LivingEntity entity) {
		if (entity.hasEffect(ModPotions.BOUNCING)) return true;
		Map<BlockPos, Long> here = blocks.get(entity.level());
		if (here == null) return false;
		Long end = here.get(entity.getOnPos());
		return end != null && end >= entity.level().getGameTime();
	}

	/** The server can be a bit behind, so this does not need the exact block. */
	boolean mayHaveBounced(LivingEntity entity) {
		if (entity.hasEffect(ModPotions.BOUNCING)) return true;
		Map<BlockPos, Long> here = blocks.get(entity.level());
		if (here == null) return false;
		for (BlockPos pos : here.keySet()) if (pos.closerToCenterThan(entity.position(), 8)) return true;
		return false;
	}

	public void forEntity(LivingEntity entity, int time) {
		entity.addEffect(new MobEffectInstance(ModPotions.BOUNCING, time, 0, true, false));
	}

	public void forBlock(Level world, BlockPos pos, int time) {
		Map<BlockPos, Long> here = blocks.computeIfAbsent(world, level -> new HashMap<>());
		long now = world.getGameTime();
		here.values().removeIf(end -> end < now);
		here.put(pos.immutable(), now + time);
	}
}

package com.teamwizardry.wizardry.common.core;

import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Records what happens to time locked entities, and plays it back in reverse when the spell runs out.
 * Every level has its own. A lock that is running when the level unloads is forgotten.
 */
public final class TimeLock {
	/** How much faster time runs backwards than it ran forwards. */
	private static final int REWIND_SPEED = 12;

	private final Map<UUID, Recording> recordings = new HashMap<>();

	private record Moment(double x, double y, double z, float yaw, float pitch, float health, int food, float saturation, float exhaustion) {
		private static Moment of(LivingEntity entity) {
			FoodData food = entity instanceof Player player ? player.getFoodData() : null;
			return new Moment(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot(), entity.getHealth(),
					food == null ? 0 : food.getFoodLevel(), food == null ? 0 : food.getSaturationLevel(), food == null ? 0 : food.getExhaustionLevel());
		}

		private void apply(LivingEntity entity) {
			entity.stopRiding();
			if (entity.isSleeping()) entity.stopSleeping();
			if (entity instanceof ServerPlayer player) player.connection.teleport(x, y, z, yaw, pitch);
			else entity.moveTo(x, y, z, yaw, pitch);
			entity.setYHeadRot(yaw);
			entity.setDeltaMovement(Vec3.ZERO);
			entity.fallDistance = 0;
			entity.setHealth(health);
			if (entity instanceof Player player) {
				player.getFoodData().setFoodLevel(food);
				player.getFoodData().setSaturation(saturation);
				player.getFoodData().setExhaustion(exhaustion);
			}
		}
	}

	private static final class Recording {
		private final List<Moment> moments = new ArrayList<>();
		private int ticksLeft;

		private Recording(int ticks) {
			ticksLeft = ticks;
		}
	}

	public boolean isLocked(Entity entity) {
		return recordings.containsKey(entity.getUUID());
	}

	/** Locks an entity. After this many ticks it goes back to how it is now. */
	public void start(LivingEntity entity, int ticks) {
		if (isLocked(entity)) return;
		Recording recording = new Recording(ticks);
		recording.moments.add(Moment.of(entity));
		recordings.put(entity.getUUID(), recording);
		entity.addEffect(new MobEffectInstance(ModPotions.TIME_LOCK, ticks, 0, false, false, true));
	}

	public void tick(ServerLevel level) {
		if (recordings.isEmpty()) return;
		for (Iterator<Map.Entry<UUID, Recording>> it = recordings.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Recording> entry = it.next();
			// Whoever died, left the level or logged out has escaped.
			if (!(level.getEntity(entry.getKey()) instanceof LivingEntity entity) || entity.isRemoved() || entity.isDeadOrDying()) {
				it.remove();
				for (ServerLevel other : level.getServer().getAllLevels())
					if (other.getEntity(entry.getKey()) instanceof LivingEntity escaped) escaped.removeEffect(ModPotions.TIME_LOCK);
				continue;
			}
			Recording recording = entry.getValue();
			List<Moment> moments = recording.moments;
			if (recording.ticksLeft > 0) {
				moments.add(Moment.of(entity));
				if (--recording.ticksLeft == 0) {
					entity.removeEffect(ModPotions.TIME_LOCK);
					level.playSound(null, entity.blockPosition(), ModSounds.SLOW_MOTION_OUT, SoundSource.NEUTRAL, 1, 1);
				}
				continue;
			}
			int next = Math.max(0, moments.size() - REWIND_SPEED);
			moments.get(next).apply(entity);
			moments.subList(next, moments.size()).clear();
			if (moments.isEmpty()) it.remove();
		}
	}
}

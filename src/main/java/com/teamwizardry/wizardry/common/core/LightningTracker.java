package com.teamwizardry.wizardry.common.core;

import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.teamwizardry.wizardry.api.LightningGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashMap;
import java.util.LinkedList;

public class LightningTracker {
	public static LightningTracker INSTANCE = new LightningTracker();

	private HashMap<Entity, TrackingEntry> entityToEntry = new HashMap<>();
	private LinkedList<TrackingEntry> newEntries = new LinkedList<>();

	private LightningTracker() {
		NeoForge.EVENT_BUS.register(this);
	}

	public void addEntity(Vec3 origin, Entity target, Entity caster, double potency, double duration) {
		double dist = target.position().subtract(origin).length();
		int numPoints = (int) (dist * LightningGenerator.POINTS_PER_DIST);
		newEntries.add(new TrackingEntry(numPoints, potency, duration, caster, target));
	}

	@SubscribeEvent
	public void stop(ServerStoppedEvent event) {
		entityToEntry.clear();
		newEntries.clear();
	}

	@SubscribeEvent
	public void tick(ServerTickEvent.Post event) {
		if (newEntries.isEmpty() && entityToEntry.isEmpty()) return;
		newEntries.forEach(e -> entityToEntry.put(e.getTarget(), e));
		newEntries.clear();
		
		entityToEntry.keySet().removeIf(entity -> {
			TrackingEntry entry = entityToEntry.get(entity);
			Entity caster = entry.getCaster();
			int ticks = entry.getTicks();
			double potency = entry.getPotency();
			double duration = entry.getDuration();
			
			if (ticks > 0) {
				// As fast as the bolt that players see.
				entry.setTicks(ticks - 6);
				return false;
			}

			if (entity.isRemoved()) return true;
			entity.igniteForSeconds((int) duration);
		
			int invTime = entity.invulnerableTime;
			entity.invulnerableTime = 0;
			if (caster instanceof Player)
				entity.hurt(new DamageSource(entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.LIGHTNING_BOLT), caster), (float) potency);
			else entity.hurt(entity.damageSources().lightningBolt(), (float) potency);
			entity.invulnerableTime = invTime;
			return true;
		});
	}
	
	private static class TrackingEntry {
		private int ticks;
		private final double potency;
		private final double duration;
		private final Entity caster;
		private final Entity target;
				
		TrackingEntry(int ticks, double potency, double duration, Entity caster, Entity target) {
			super();
			this.ticks = ticks;
			this.potency = potency;
			this.duration = duration;
			this.caster = caster;
			this.target = target;
		}
		
		public final void setTicks( int ticks ) {
			this.ticks = ticks;
		}
		
		public final int getTicks() {
			return ticks;
		}

		public final double getPotency() {
			return potency;
		}
		
		public final double getDuration() {
			return duration;
		}

		public final Entity getCaster() {
			return caster;
		}
		
		public final Entity getTarget() {
			return target;
		}
	}
}

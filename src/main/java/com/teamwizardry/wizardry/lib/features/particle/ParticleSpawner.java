package com.teamwizardry.wizardry.lib.features.particle;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpListGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Spawns particles along paths, over time. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class ParticleSpawner {
	private static final List<Pending> PENDING = new ArrayList<>();

	private ParticleSpawner() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (Minecraft.getInstance().isPaused()) return;
		PENDING.removeIf(pending -> {
			if (pending.ticks-- > 0) return false;
			ParticleRenderManager.spawn(pending.particle);
			return true;
		});
	}

	static void clear() {
		PENDING.clear();
	}

	public static void spawn(ParticleBuilder builder, Level world, InterpFunction<Vec3> curve, int particleCount) {
		spawn(builder, world, curve, particleCount, 0);
	}

	public static void spawn(ParticleBuilder builder, Level world, InterpFunction<Vec3> curve, int particleCount, int travelTime) {
		spawn(builder, world, curve, particleCount, travelTime, (t, b) -> {
		});
	}

	public static void spawn(ParticleBuilder builder, Level world, InterpFunction<Vec3> curve, int particleCount, int travelTime, BiConsumer<Float, ParticleBuilder> callback) {
		Minecraft mc = Minecraft.getInstance();
		int room = ParticleRenderManager.MAX_PARTICLES - ParticleRenderManager.count() - PENDING.size();
		if (world == null || room <= 0 || mc.isPaused()) return;

		ParticleStatus status = mc.options.particles().get();
		float multiplier = status == ParticleStatus.ALL ? 1 : status == ParticleStatus.DECREASED ? 0.5f : 0.25f;
		// The original never spawned fewer than two. That is too many for who wants few particles.
		int count = Math.min(room, (int) Math.max(status == ParticleStatus.ALL ? 2 : 1, particleCount * multiplier));
		for (float t : InterpListGenerator.getIndexList(count)) {
			callback.accept(t, builder);
			ParticleBase particle = builder.build(world, curve.get(t));
			if (particle != null) PENDING.add(new Pending(particle, (int) Math.floor(t * (double) travelTime)));
		}
	}

	private static final class Pending {
		private final ParticleBase particle;
		private int ticks;

		private Pending(ParticleBase particle, int ticks) {
			this.particle = particle;
			this.ticks = ticks;
		}
	}
}

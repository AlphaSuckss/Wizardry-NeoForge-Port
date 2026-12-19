package com.teamwizardry.wizardry.lib.features.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.awt.Color;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** One live particle. Built by {@link ParticleBuilder}; ticked and drawn by {@link ParticleRenderManager}. */
public class ParticleBase {
	private static final double RADIUS = 0.1;
	private static final BlockPos.MutableBlockPos VISITED = new BlockPos.MutableBlockPos();

	private final Level world;
	private final Vec3 origin;
	private final ParticleBuilder s;

	private Vec3 pos;
	private Vec3 prevPos;
	private Vec3 velocity;
	private Vec3 lastInterp;
	private Vec3 lastInterpMotion = Vec3.ZERO;
	private int age;
	private boolean collided;
	private boolean expired;

	// How it looks. This only changes with the age, so once per tick is enough.
	private int color;
	private float scale;
	private float rotation;
	private int light;
	private long lightPos;

	ParticleBase(Level world, Vec3 position, ParticleBuilder settings) {
		this.world = world;
		this.origin = position;
		this.s = settings;
		this.velocity = settings.motion;
		this.lastInterp = settings.positionFunc.get(settings.animStart);
		this.pos = settings.positionEnabled ? position.add(lastInterp) : position;
		this.prevPos = pos;
		updateLook();
	}

	public ParticleRenderLayer getLayer() {
		return s.renderFunc.getLayer();
	}

	public Level getWorld() {
		return world;
	}

	public Vec3 getPos() {
		return pos;
	}

	public void setPos(Vec3 pos) {
		this.pos = pos;
	}

	public Vec3 getVelocity() {
		return velocity;
	}

	public void setVelocity(Vec3 velocity) {
		this.velocity = velocity;
	}

	public Vec3 getAcceleration() {
		return s.acceleration;
	}

	public void setAcceleration(Vec3 acceleration) {
		s.acceleration = acceleration;
	}

	public int getAge() {
		return age;
	}

	public int getLifetime() {
		return s.lifetime;
	}

	public boolean isAlive() {
		return !expired;
	}

	public void setExpired() {
		expired = true;
	}

	private float animPos() {
		return s.animStart + (s.animEnd - s.animStart) * (age / (float) Math.max(1, s.lifetime));
	}

	public void onUpdate() {
		prevPos = pos;
		if (++age > s.lifetime) setExpired();

		if (s.positionEnabled) {
			Vec3 interp = s.positionFunc.get(Mth.clamp(animPos(), 0, 1));
			if (s.movementMode == EnumMovementMode.TOWARD_POINT) {
				velocity = interp.add(origin).subtract(pos);
			} else {
				Vec3 motion = interp.subtract(lastInterp);
				velocity = velocity.add(motion).subtract(lastInterpMotion);
				lastInterpMotion = motion;
			}
			lastInterp = interp;
		}

		move();

		if (s.motionCalculation) {
			if (s.jitterChance > 0) {
				ThreadLocalRandom rand = ThreadLocalRandom.current();
				if (rand.nextDouble() < s.jitterChance)
					velocity = velocity.add(s.jitterMagnitude.multiply(rand.nextDouble() * 2 - 1, rand.nextDouble() * 2 - 1, rand.nextDouble() * 2 - 1));
			}
			Vec3 a = s.acceleration;
			Vec3 d = s.deceleration;
			velocity = new Vec3((velocity.x + a.x) * d.x, (velocity.y + a.y) * d.y, (velocity.z + a.z) * d.z);
			if (collided) velocity = velocity.multiply(s.friction);
		}
		if (s.tickFunction != null) s.tickFunction.tick(this);
		updateLook();
	}

	private void updateLook() {
		float i = Mth.clamp(animPos(), 0, 1);
		Color shown = s.colorFunc.get(i);
		float alpha = Mth.clamp(s.alphaFunc.get(i) * shown.getAlpha() / 255f, 0, 1);
		color = FastColor.ARGB32.color((int) (alpha * 255), shown.getRed(), shown.getGreen(), shown.getBlue());
		scale = s.scaleFunc.get(i);
		rotation = s.rotationFunc.get(i);

		long at = BlockPos.asLong(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
		if (at == lightPos && age % 8 != 0) return;
		lightPos = at;
		BlockPos block = BlockPos.of(at);
		light = world.hasChunkAt(block) ? LevelRenderer.getLightColor(world, block) : 0;
	}

	private void move() {
		collided = false;
		Vec3 wanted = velocity;
		if (wanted.x == 0 && wanted.y == 0 && wanted.z == 0) return;
		Vec3 moved = s.canCollide && mayHitBlocks(wanted) ? Entity.collideBoundingBox(null, wanted, new AABB(pos.subtract(RADIUS, RADIUS, RADIUS), pos.add(RADIUS, RADIUS, RADIUS)), world, List.of()) : wanted;
		pos = pos.add(moved);
		if (moved != wanted) velocity = new Vec3(bounce(wanted.x, moved.x), bounce(wanted.y, moved.y), bounce(wanted.z, moved.z));
	}

	/** Most particles fly through air, which is much faster to find out than where they would stop. */
	private boolean mayHitBlocks(Vec3 motion) {
		int minX = Mth.floor(pos.x + Math.min(0, motion.x) - RADIUS), maxX = Mth.floor(pos.x + Math.max(0, motion.x) + RADIUS);
		// Fences reach into the block above.
		int minY = Mth.floor(pos.y + Math.min(0, motion.y) - RADIUS - 0.5), maxY = Mth.floor(pos.y + Math.max(0, motion.y) + RADIUS);
		int minZ = Mth.floor(pos.z + Math.min(0, motion.z) - RADIUS), maxZ = Mth.floor(pos.z + Math.max(0, motion.z) + RADIUS);
		if ((maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1) > 64) return world.hasChunkAt(BlockPos.containing(pos));
		for (int x = minX; x <= maxX; x++)
			for (int z = minZ; z <= maxZ; z++) {
				if (!world.hasChunk(x >> 4, z >> 4)) return false;
				for (int y = minY; y <= maxY; y++) {
					BlockState state = world.getBlockState(VISITED.set(x, y, z));
					if (!state.isAir() && !state.getCollisionShape(world, VISITED).isEmpty()) return true;
				}
			}
		return false;
	}

	private double bounce(double wanted, double got) {
		if (wanted == got) return wanted;
		collided = true;
		return s.canBounce ? wanted * -s.bounceMagnitude : 0;
	}

	void render(VertexConsumer buffer, ParticleView view, float partialTicks) {
		if (color >>> 24 == 0) return;
		float x = (float) (Mth.lerp(partialTicks, prevPos.x, pos.x) - view.x);
		float y = (float) (Mth.lerp(partialTicks, prevPos.y, pos.y) - view.y);
		float z = (float) (Mth.lerp(partialTicks, prevPos.z, pos.z) - view.z);
		if (!view.frustum.testSphere(x, y, z, Math.abs(scale) * 0.15f)) return;
		s.renderFunc.render(buffer, view, x, y, z, scale, rotation, color, light);
	}
}

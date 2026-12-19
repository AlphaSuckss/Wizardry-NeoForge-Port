package com.teamwizardry.wizardry.client.core.renderer;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.entity.EntityUnicorn;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * The rainbow behind unicorns that move.
 * Created by Demoniaque.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class UnicornTrailRenderer {
	private static final int LIFETIME = 500;
	private static final double MIN_SPEED = 0.05;
	private static final Map<EntityUnicorn, Deque<Point>> TRAILS = new HashMap<>();

	private record Point(Vec3 left, Vec3 right, long time) {
	}

	private UnicornTrailRenderer() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		TRAILS.keySet().removeIf(unicorn -> unicorn.isRemoved() || unicorn.level() != mc.level);
		if (mc.level == null || mc.isPaused()) return;
		long time = mc.level.getGameTime();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof EntityUnicorn unicorn)) continue;
			Deque<Point> trail = TRAILS.computeIfAbsent(unicorn, key -> new ArrayDeque<>());
			while (!trail.isEmpty() && time - trail.getFirst().time > LIFETIME) trail.removeFirst();

			Vec3 motion = new Vec3(unicorn.getX() - unicorn.xo, unicorn.getY() - unicorn.yo, unicorn.getZ() - unicorn.zo);
			if (Math.abs(motion.x) >= MIN_SPEED || Math.abs(motion.y) >= MIN_SPEED || Math.abs(motion.z) >= MIN_SPEED) {
				Vec3 look = motion.normalize();
				Vec3 back = unicorn.position().subtract(look).add(0, 0.1, 0);
				Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(0.525);
				trail.addLast(new Point(back.subtract(side), back.add(side), time));
			} else if (!trail.isEmpty()) trail.removeFirst();
		}
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !TRAILS.isEmpty()) GlStateManager.inWorld(event, UnicornTrailRenderer::draw);
	}

	private static void draw() {
		long time = Minecraft.getInstance().level.getGameTime();
		GlStateManager.disableCull();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
		Tessellator tessellator = Tessellator.getInstance();
		for (Deque<Point> trail : TRAILS.values()) {
			if (trail.size() < 2) continue;
			BufferBuilder buffer = tessellator.getBuffer();
			buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
			for (Point point : trail) {
				long age = time - point.time;
				int color = Color.HSBtoRGB(age % 360 / 360f, 1, 1);
				int alpha = (int) (Mth.clamp(Math.log(age + 1) / 2, 0, 1) * 80);
				buffer.pos(point.left.x, point.left.y, point.left.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
				buffer.pos(point.right.x, point.right.y, point.right.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
			}
			tessellator.draw();
		}
		GlStateManager.enableTexture2D();
		GlStateManager.depthMask(true);
	}
}

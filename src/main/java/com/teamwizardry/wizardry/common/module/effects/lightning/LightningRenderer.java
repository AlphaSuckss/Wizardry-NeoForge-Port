package com.teamwizardry.wizardry.common.module.effects.lightning;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import java.util.List;
import com.mojang.datafixers.util.Pair;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.TreeNode;
import com.teamwizardry.wizardry.lib.features.sprite.Sprite;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

import static org.lwjgl.opengl.GL11.GL_ONE;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;

/**
 * Created by Demoniaque.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public class LightningRenderer {

	private static Sprite streakBase = new Sprite(Wizardry.location("textures/particles/streak_base.png"));
	private static Sprite streakCorner = new Sprite(Wizardry.location("textures/particles/streak_corner.png"));
	/** A bolt fades by this much per tick. */
	private static final int SPEED = 3;
	private static final int OUTER = 0xDA83FF;
	private static final int CORE = 0xFFFFFF;
	private static final List<LightningBolt> bolts = new ArrayList<>();
	private static Level level;

	public static void addBolt(TreeNode<Vec3> points, int maxTick) {
		bolts.add(new LightningBolt(points, maxTick));
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != level) bolts.clear();
		level = mc.level;
		if (!bolts.isEmpty() && !mc.isPaused()) bolts.removeIf(bolt -> (bolt.tick -= SPEED) <= 0);
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !bolts.isEmpty()) GlStateManager.inWorld(event, () -> draw(event));
	}

	private record Quad(Vec3 from, Vec3 to, Vec3 side, int color, int alpha) {
	}

	private static void draw(RenderLevelStageEvent event) {
		float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 eyes = event.getCamera().getPosition();
		List<Quad> lines = new ArrayList<>();
		List<Quad> ends = new ArrayList<>();
		for (LightningBolt bolt : bolts) {
			float progress = Mth.clamp((bolt.tick - partialTicks * SPEED) / bolt.maxTick, 0, 1);
			int size = bolt.points.size();
			for (int i = 0; i < size; i++) {
				if (1f - (i / (size - 1.0f)) < progress / 2) continue;
				for (Pair<Vec3, Vec3> beam : bolt.points.get(i)) {
					Vec3 from = beam.getFirst();
					Vec3 to = beam.getSecond();
					Vec3 normal = from.subtract(to).cross(eyes.subtract(to)).normalize();
					Vec3 along = to.subtract(from).normalize();
					int alpha = (int) (255 * progress);
					add(lines, ends, from, to, normal.scale(0.08 * RandUtil.nextDouble(1, 1.5)), along.scale(0.1), OUTER, alpha);
					add(lines, ends, from, to, normal.scale(0.05 * RandUtil.nextDouble(0.3, 0.5)), along.scale(0.01), CORE, alpha);
				}
			}
		}

		GlStateManager.depthMask(false);
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GL_SRC_ALPHA, GL_ONE);
		draw(streakBase, lines);
		draw(streakCorner, ends);
		GlStateManager.depthMask(true);
	}

	private static void add(List<Quad> lines, List<Quad> ends, Vec3 from, Vec3 to, Vec3 side, Vec3 cap, int color, int alpha) {
		lines.add(new Quad(from, to, side, color, alpha));
		ends.add(new Quad(from, from.subtract(cap), side, color, alpha));
		ends.add(new Quad(to, to.add(cap), side, color, alpha));
	}

	private static void draw(Sprite sprite, List<Quad> quads) {
		if (quads.isEmpty()) return;
		sprite.bind();
		Tessellator tessellator = Tessellator.getInstance();
		BufferBuilder vb = tessellator.getBuffer();
		vb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for (Quad quad : quads) {
			vertex(vb, quad, quad.from.add(quad.side), 1, 1);
			vertex(vb, quad, quad.from.subtract(quad.side), 1, 0);
			vertex(vb, quad, quad.to.subtract(quad.side), 0, 0);
			vertex(vb, quad, quad.to.add(quad.side), 0, 1);
		}
		tessellator.draw();
	}

	private static void vertex(BufferBuilder vb, Quad quad, Vec3 pos, int u, int v) {
		vb.pos(pos.x, pos.y, pos.z).tex(u, v).color(quad.color >> 16 & 255, quad.color >> 8 & 255, quad.color & 255, quad.alpha).endVertex();
	}

	public static class LightningBolt {

		public final ArrayList<ArrayList<Pair<Vec3, Vec3>>> points;
		public final int maxTick;
		public int tick;

		public LightningBolt(TreeNode<Vec3> points, int maxTick) {
			this.points = new ArrayList<>();
			this.maxTick = maxTick;
			this.tick = maxTick;

			Queue<TreeNode<Vec3>> queue = new LinkedList<>();
			Queue<TreeNode<Vec3>> temp = new LinkedList<>();
			ArrayList<Pair<Vec3, Vec3>> frameList = new ArrayList<>();

			queue.add(points);

			while (!queue.isEmpty()) {
				TreeNode<Vec3> node = queue.remove();
				temp.addAll(node.getChildren());
				for (TreeNode<Vec3> child : node.getChildren())
					frameList.add(new Pair<>(node.getData(), child.getData()));
				
				if (queue.isEmpty()) {
					this.points.add(frameList);
					frameList = new ArrayList<>();

					queue = temp;
					temp = new LinkedList<>();
				}
			}
		}
	}
}

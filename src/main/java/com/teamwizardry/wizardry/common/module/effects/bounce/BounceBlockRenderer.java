package com.teamwizardry.wizardry.common.module.effects.bounce;

import java.lang.ref.WeakReference;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashSet;
import java.util.Set;

import static org.lwjgl.opengl.GL11.GL_QUADS;

/**
 * Created by Demoniaque.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public class BounceBlockRenderer {

	private static final ResourceLocation SLIME = ResourceLocation.withDefaultNamespace("textures/block/slime_block.png");

	private static Set<BounceTracker> bounceTrackers = new HashSet<>();

	public static void addBounce(Level world, BlockPos pos, int expiry) {
		bounceTrackers.removeIf(tracker -> tracker.pos.equals(pos));
		bounceTrackers.add(new BounceTracker(world, pos, expiry));
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !bounceTrackers.isEmpty() && Minecraft.getInstance().level != null) GlStateManager.inWorld(event, BounceBlockRenderer::draw);
	}

	private static void draw() {
		Level level = Minecraft.getInstance().level;
		bounceTrackers.removeIf(tracker -> tracker.world.get() != level || level.getGameTime() > tracker.end);
		if (bounceTrackers.isEmpty()) return;

		GlStateManager.enablePolygonOffset();
		GlStateManager.doPolygonOffset(-0.1f, -1000f);
		GlStateManager.enableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.disableCull();
		GlStateManager.bindTexture(SLIME);

		Tessellator tess = Tessellator.getInstance();
		BufferBuilder bb = tess.getBuffer();
		bb.begin(GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for (BounceTracker tracker : bounceTrackers) {
			VoxelShape shape = level.getBlockState(tracker.pos).getCollisionShape(level, tracker.pos);
			if (shape.isEmpty()) continue;
			AABB box = shape.bounds().move(tracker.pos);
			quad(bb, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ);
			quad(bb, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ);
			quad(bb, box.minX, box.minY, box.minZ, box.minX, box.maxY, box.minZ, box.minX, box.maxY, box.maxZ, box.minX, box.minY, box.maxZ);
			quad(bb, box.maxX, box.minY, box.minZ, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, box.maxX, box.minY, box.maxZ);
			quad(bb, box.minX, box.minY, box.minZ, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, box.maxX, box.minY, box.minZ);
			quad(bb, box.minX, box.minY, box.maxZ, box.minX, box.maxY, box.maxZ, box.maxX, box.maxY, box.maxZ, box.maxX, box.minY, box.maxZ);
		}
		tess.draw();

		GlStateManager.enableCull();
		GlStateManager.disablePolygonOffset();
	}

	private static void quad(BufferBuilder bb, double... corners) {
		for (int i = 0; i < 4; i++)
			bb.pos(corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2]).tex(i == 1 || i == 2 ? 1 : 0, i > 1 ? 1 : 0).color(1f, 1f, 1f, 0.8f).endVertex();
	}

	private static class BounceTracker {
		private final WeakReference<Level> world;
		private final BlockPos pos;
		private final long end;

		private BounceTracker(Level world, BlockPos pos, int expiry) {
			this.world = new WeakReference<>(world);
			this.pos = pos;
			this.end = world.getGameTime() + expiry;
		}
	}
}

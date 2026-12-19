package com.teamwizardry.wizardry.api.util;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public final class RenderUtils {
	private RenderUtils() {
	}

	private static Color rainbow() {
		return new Color(Color.HSBtoRGB(ClientTickHandler.getTicks() % 200 / 200F, 0.6F, 1F));
	}

	private static void lines(int mode, boolean depth, Color color, Consumer<BufferBuilder> drawing) {
		if (depth) GlStateManager.enableDepth();
		else GlStateManager.disableDepth();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		GlStateManager.color(color.getRed() / 255f, color.getGreen() / 255f, color.getBlue() / 255f, color.getAlpha() / 255f);
		GlStateManager.disableTexture2D();
		Tessellator tessellator = Tessellator.getInstance();
		tessellator.getBuffer().begin(mode, DefaultVertexFormats.POSITION_COLOR);
		drawing.accept(tessellator.getBuffer());
		tessellator.draw();
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableTexture2D();
		GlStateManager.enableDepth();
		GlStateManager.disableBlend();
	}

	@Nullable
	private static List<Vec3> recording;

	/** The outlines of blocks and their faces that some code would draw, two points for every edge. */
	public static List<Vec3> record(Runnable drawing) {
		List<Vec3> edges = recording = new ArrayList<>();
		try {
			drawing.run();
		} finally {
			recording = null;
		}
		return edges;
	}

	/** Draws what {@link #record} returned. */
	public static void drawEdges(List<Vec3> edges) {
		drawEdges(edges, rainbow());
	}

	private static void drawEdges(List<Vec3> edges, Color color) {
		if (!edges.isEmpty()) lines(GL11.GL_LINES, false, color, buffer -> edges.forEach(point -> vertex(buffer, point)));
	}

	private static void vertex(BufferBuilder buffer, Vec3 pos) {
		buffer.pos(pos.x, pos.y, pos.z).endVertex();
	}

	public static void drawLine(List<Vec3> points, Color color, boolean depth) {
		lines(GL11.GL_LINE_STRIP, depth, color, buffer -> points.forEach(point -> vertex(buffer, point)));
	}

	public static void drawCubeOutline(Level world, BlockPos pos, BlockState state) {
		drawCubeOutline(world, pos, state, rainbow());
	}

	public static void drawCubeOutline(Level world, BlockPos pos, BlockState state, Color color) {
		VoxelShape shape = state.getShape(world, pos);
		if (shape.isEmpty()) return;
		AABB box = shape.bounds().move(pos);
		if (recording != null) {
			Shapes.create(box).forAllEdges((x1, y1, z1, x2, y2, z2) -> {
				recording.add(new Vec3(x1, y1, z1));
				recording.add(new Vec3(x2, y2, z2));
			});
			return;
		}
		lines(GL11.GL_LINES, false, color, buffer -> Shapes.create(box).forAllEdges((x1, y1, z1, x2, y2, z2) -> {
			buffer.pos(x1, y1, z1).endVertex();
			buffer.pos(x2, y2, z2).endVertex();
		}));
	}

	public static void drawCircle(Vec3 pos, double radius, boolean flattenToScreen, boolean enableDepth) {
		drawCircle(pos, radius, flattenToScreen, enableDepth, rainbow());
	}

	public static void drawCircle(Vec3 pos, double radius, boolean flattenToScreen, boolean enableDepth, Color color) {
		GlStateManager.at(pos.x, pos.y + 0.01, pos.z, () -> drawCircle(radius, flattenToScreen, enableDepth, color));
	}

	private static void drawCircle(double radius, boolean flattenToScreen, boolean enableDepth, Color color) {
		if (flattenToScreen) GlStateManager.faceCamera();
		lines(GL11.GL_LINE_STRIP, enableDepth, color, buffer -> {
			for (int i = 0; i <= 90; i++) {
				double x = radius * Math.cos(i / 90.0 * Math.PI * 2);
				double z = radius * Math.sin(i / 90.0 * Math.PI * 2);
				if (flattenToScreen) buffer.pos(x, z, 0).endVertex();
				else buffer.pos(x, 0, z).endVertex();
			}
		});
	}

	public static void drawFaceOutline(BlockPos pos, Direction facing) {
		drawFaceOutline(pos, facing, rainbow());
	}

	public static void drawFaceOutline(BlockPos pos, Direction facing, Color color) {
		Vec3 center = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.5));
		Direction[] sides = PosUtils.getPerpendicularFacings(facing);
		Direction a = sides[0];
		Direction b = Arrays.stream(sides).filter(side -> side.getAxis() != a.getAxis()).findFirst().orElseThrow();
		Vec3 u = Vec3.atLowerCornerOf(a.getNormal()).scale(0.5);
		Vec3 v = Vec3.atLowerCornerOf(b.getNormal()).scale(0.5);
		Vec3[] corners = {center.add(u).add(v), center.add(u).subtract(v), center.subtract(u).subtract(v), center.subtract(u).add(v)};
		List<Vec3> edges = recording != null ? recording : new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			edges.add(corners[i]);
			edges.add(corners[(i + 1) % 4]);
		}
		if (recording == null) drawEdges(edges, color);
	}
}

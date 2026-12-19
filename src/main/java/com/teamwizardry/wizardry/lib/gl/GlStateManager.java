package com.teamwizardry.wizardry.lib.gl;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;

/**
 * The fixed-function calls Wizardry's renderers use, on top of {@link RenderSystem}.
 * The matrix is RenderSystem's model view stack, so it must be balanced; {@link #within} sets it up from a pose stack.
 */
public final class GlStateManager {
	/** Not the game's shared buffers: flushing those here would draw the blocks and entities waiting in them with our matrix. */
	public static final MultiBufferSource.BufferSource OWN_BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(786432));
	private static boolean texture = true;
	private static MultiBufferSource buffers;
	private static int light = LightTexture.FULL_BRIGHT;

	private GlStateManager() {
	}

	/** Runs drawing code in the space of a pose stack, then puts the render state back. */
	public static void within(PoseStack pose, @Nullable MultiBufferSource source, int packedLight, Runnable drawing) {
		MultiBufferSource oldBuffers = buffers;
		int oldLight = light;
		buffers = source;
		light = packedLight;
		Matrix4fStack stack = RenderSystem.getModelViewStack();
		stack.pushMatrix();
		stack.mul(pose.last().pose());
		RenderSystem.applyModelViewMatrix();
		RenderSystem.enableDepthTest();
		try {
			drawing.run();
		} finally {
			stack.popMatrix();
			RenderSystem.applyModelViewMatrix();
			buffers = oldBuffers;
			light = oldLight;
			resetState();
		}
	}

	/** Runs drawing code in world coordinates, once per frame after the particles. */
	public static void inWorld(RenderLevelStageEvent event, Runnable drawing) {
		aroundCamera(event, () -> {
			// The vertices are moved, not the matrix, as that is too coarse far from the center of the world.
			origin = event.getCamera().getPosition();
			try {
				drawing.run();
			} finally {
				origin = Vec3.ZERO;
			}
		});
	}

	/** What is taken off the position of every vertex, see {@link #inWorld}. */
	private static Vec3 origin = Vec3.ZERO;

	static Vec3 getOrigin() {
		return origin;
	}

	/** Runs drawing code with a place in the world at 0, 0, 0. Only for {@link #inWorld}. */
	public static void at(double x, double y, double z, Runnable drawing) {
		Vec3 old = origin;
		pushMatrix();
		translate(x - old.x, y - old.y, z - old.z);
		origin = Vec3.ZERO;
		try {
			drawing.run();
		} finally {
			origin = old;
			popMatrix();
		}
	}

	/** Like {@link #inWorld}, but the camera is at 0, 0, 0, which is exact at any distance from the center of the world. */
	public static void aroundCamera(RenderLevelStageEvent event, Runnable drawing) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		Matrix4fStack stack = RenderSystem.getModelViewStack();
		stack.pushMatrix();
		stack.identity();
		try {
			PoseStack pose = new PoseStack();
			pose.last().pose().set(event.getModelViewMatrix());
			within(pose, null, LightTexture.FULL_BRIGHT, drawing);
		} finally {
			stack.popMatrix();
			RenderSystem.applyModelViewMatrix();
		}
	}

	/** Turns the matrix so that flat things face the camera. */
	public static void faceCamera() {
		RenderSystem.getModelViewStack().rotate(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
		RenderSystem.applyModelViewMatrix();
	}

	/** Draws a model that was registered on its own, with the light of the place. */
	public static void renderModel(ModelResourceLocation location) {
		batchModel(location, new PoseStack());
		drawBatch();
	}

	/** Like {@link #renderModel}, but it waits for {@link #drawBatch}. */
	public static void batchModel(ModelResourceLocation location, PoseStack pose) {
		Minecraft mc = Minecraft.getInstance();
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), OWN_BUFFERS.getBuffer(Sheets.translucentCullBlockSheet()), null, mc.getModelManager().getModel(location), 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
	}

	/** Like {@link #renderItem}, but it waits for {@link #drawBatch}. */
	public static void batchItem(ItemStack stack, ItemDisplayContext context, int packedLight, PoseStack pose) {
		Minecraft mc = Minecraft.getInstance();
		mc.getItemRenderer().renderStatic(stack, context, packedLight, OverlayTexture.NO_OVERLAY, pose, OWN_BUFFERS, mc.level, 0);
	}

	public static void drawBatch() {
		OWN_BUFFERS.endBatch();
	}

	/** Draws a block as a see-through ghost. */
	public static void renderGhostBlock(BlockState state, float alpha) {
		if (state.getRenderShape() != RenderShape.MODEL) return;
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = OWN_BUFFERS;
		VertexConsumer ghost = new VertexConsumerWrapper(source.getBuffer(Sheets.translucentCullBlockSheet())) {
			@Override
			public VertexConsumer setColor(int r, int g, int b, int a) {
				super.setColor(r, g, b, (int) (a * alpha));
				return this;
			}
		};
		mc.getBlockRenderer().getModelRenderer().renderModel(new PoseStack().last(), ghost, state, mc.getBlockRenderer().getBlockModel(state), 1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		source.endBatch();
	}

	public static void resetState() {
		texture = true;
		color(1, 1, 1, 1);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.enableCull();
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.colorMask(true, true, true, true);
	}

	/** The light at the place being drawn. */
	public static int light() {
		return light;
	}

	static boolean isTextureEnabled() {
		return texture;
	}

	/** Draws an item or block model at the current matrix. */
	public static void renderItem(ItemStack stack, ItemDisplayContext context, int packedLight) {
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = OWN_BUFFERS;
		mc.getItemRenderer().renderStatic(stack, context, packedLight, OverlayTexture.NO_OVERLAY, new PoseStack(), source, mc.level, 0);
		source.endBatch();
	}

	public static void renderBlock(BlockState state, int packedLight) {
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = OWN_BUFFERS;
		mc.getBlockRenderer().renderSingleBlock(state, new PoseStack(), source, packedLight, OverlayTexture.NO_OVERLAY);
		source.endBatch();
	}

	// Matrix

	public static void pushMatrix() {
		RenderSystem.getModelViewStack().pushMatrix();
	}

	public static void popMatrix() {
		RenderSystem.getModelViewStack().popMatrix();
		RenderSystem.applyModelViewMatrix();
	}

	public static void translate(double x, double y, double z) {
		RenderSystem.getModelViewStack().translate((float) x, (float) y, (float) z);
		RenderSystem.applyModelViewMatrix();
	}

	public static void scale(double x, double y, double z) {
		RenderSystem.getModelViewStack().scale((float) x, (float) y, (float) z);
		RenderSystem.applyModelViewMatrix();
	}

	public static void rotate(double degrees, double x, double y, double z) {
		if (x == 0 && y == 0 && z == 0) return;
		RenderSystem.getModelViewStack().rotate((float) Math.toRadians(degrees), new Vector3f((float) x, (float) y, (float) z).normalize());
		RenderSystem.applyModelViewMatrix();
	}

	public static void multMatrix(Matrix4f matrix) {
		RenderSystem.getModelViewStack().mul(matrix);
		RenderSystem.applyModelViewMatrix();
	}

	// State

	public static void color(float r, float g, float b, float a) {
		RenderSystem.setShaderColor(r, g, b, a);
	}

	public static void color(float r, float g, float b) {
		color(r, g, b, 1);
	}

	public static void bindTexture(ResourceLocation location) {
		RenderSystem.setShaderTexture(0, location);
	}

	public static void enableTexture2D() {
		texture = true;
	}

	public static void disableTexture2D() {
		texture = false;
	}

	public static void enableBlend() {
		RenderSystem.enableBlend();
	}

	public static void disableBlend() {
		RenderSystem.disableBlend();
	}

	public static void blendFunc(SourceFactor source, DestFactor dest) {
		RenderSystem.blendFunc(source.factor, dest.factor);
	}

	public static void blendFunc(int source, int dest) {
		RenderSystem.blendFunc(source, dest);
	}

	public static void tryBlendFuncSeparate(SourceFactor source, DestFactor dest, SourceFactor sourceAlpha, DestFactor destAlpha) {
		RenderSystem.blendFuncSeparate(source.factor, dest.factor, sourceAlpha.factor, destAlpha.factor);
	}

	public static void enableCull() {
		RenderSystem.enableCull();
	}

	public static void disableCull() {
		RenderSystem.disableCull();
	}

	public static void enableDepth() {
		RenderSystem.enableDepthTest();
	}

	public static void disableDepth() {
		RenderSystem.disableDepthTest();
	}

	public static void depthMask(boolean mask) {
		RenderSystem.depthMask(mask);
	}

	public static void depthFunc(int func) {
		RenderSystem.depthFunc(func);
	}

	public static void colorMask(boolean r, boolean g, boolean b, boolean a) {
		RenderSystem.colorMask(r, g, b, a);
	}

	public static void glLineWidth(float width) {
		RenderSystem.lineWidth(width);
	}

	public static void enablePolygonOffset() {
		RenderSystem.enablePolygonOffset();
	}

	public static void disablePolygonOffset() {
		RenderSystem.disablePolygonOffset();
	}

	public static void doPolygonOffset(float factor, float units) {
		RenderSystem.polygonOffset(factor, units);
	}

	public enum SourceFactor {
		ONE(GL11.GL_ONE), ZERO(GL11.GL_ZERO), SRC_ALPHA(GL11.GL_SRC_ALPHA), ONE_MINUS_SRC_ALPHA(GL11.GL_ONE_MINUS_SRC_ALPHA), SRC_COLOR(GL11.GL_SRC_COLOR), DST_COLOR(GL11.GL_DST_COLOR), ONE_MINUS_DST_COLOR(GL11.GL_ONE_MINUS_DST_COLOR);

		private final int factor;

		SourceFactor(int factor) {
			this.factor = factor;
		}
	}

	public enum DestFactor {
		ONE(GL11.GL_ONE), ZERO(GL11.GL_ZERO), SRC_ALPHA(GL11.GL_SRC_ALPHA), ONE_MINUS_SRC_ALPHA(GL11.GL_ONE_MINUS_SRC_ALPHA), SRC_COLOR(GL11.GL_SRC_COLOR), ONE_MINUS_SRC_COLOR(GL11.GL_ONE_MINUS_SRC_COLOR), DST_COLOR(GL11.GL_DST_COLOR);

		private final int factor;

		DestFactor(int factor) {
			this.factor = factor;
		}
	}
}

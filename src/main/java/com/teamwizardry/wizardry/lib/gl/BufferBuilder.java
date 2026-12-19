package com.teamwizardry.wizardry.lib.gl;

import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;

/**
 * Immediate-mode drawing with the old call order (pos, tex, color, endVertex), on top of the current vertex pipeline.
 * Vertices are drawn with the current {@link GlStateManager} matrix, colour and texture.
 */
public final class BufferBuilder {
	private com.mojang.blaze3d.vertex.BufferBuilder builder;
	private boolean textured;
	private double x, y, z;
	private float u, v;
	private int r = 255, g = 255, b = 255, a = 255;
	private double offsetX, offsetY, offsetZ;

	BufferBuilder() {
	}

	public void begin(int glMode, DefaultVertexFormats format) {
		VertexFormat.Mode mode = switch (glMode) {
			case GL11.GL_LINES -> VertexFormat.Mode.DEBUG_LINES;
			case GL11.GL_LINE_STRIP -> VertexFormat.Mode.DEBUG_LINE_STRIP;
			case GL11.GL_TRIANGLES -> VertexFormat.Mode.TRIANGLES;
			case GL11.GL_TRIANGLE_STRIP -> VertexFormat.Mode.TRIANGLE_STRIP;
			case GL11.GL_TRIANGLE_FAN -> VertexFormat.Mode.TRIANGLE_FAN;
			case GL11.GL_QUADS -> VertexFormat.Mode.QUADS;
			default -> throw new IllegalArgumentException("Unsupported draw mode " + glMode);
		};
		textured = format != DefaultVertexFormats.POSITION && format != DefaultVertexFormats.POSITION_COLOR && GlStateManager.isTextureEnabled();
		builder = Tesselator.getInstance().begin(mode, textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR);
		Vec3 origin = GlStateManager.getOrigin();
		setTranslation(-origin.x, -origin.y, -origin.z);
		reset();
	}

	private void reset() {
		r = g = b = a = 255;
		u = v = 0;
	}

	public void setTranslation(double x, double y, double z) {
		offsetX = x;
		offsetY = y;
		offsetZ = z;
	}

	public BufferBuilder pos(double x, double y, double z) {
		this.x = x + offsetX;
		this.y = y + offsetY;
		this.z = z + offsetZ;
		return this;
	}

	public BufferBuilder tex(double u, double v) {
		this.u = (float) u;
		this.v = (float) v;
		return this;
	}

	public BufferBuilder color(int r, int g, int b, int a) {
		this.r = Mth.clamp(r, 0, 255);
		this.g = Mth.clamp(g, 0, 255);
		this.b = Mth.clamp(b, 0, 255);
		this.a = Mth.clamp(a, 0, 255);
		return this;
	}

	public BufferBuilder color(float r, float g, float b, float a) {
		return color((int) (r * 255), (int) (g * 255), (int) (b * 255), (int) (a * 255));
	}

	public BufferBuilder normal(float x, float y, float z) {
		return this;
	}

	public void endVertex() {
		VertexConsumer vertex = builder.addVertex((float) x, (float) y, (float) z);
		if (textured) vertex.setUv(u, v);
		vertex.setColor(r, g, b, a);
		reset();
	}

	void draw() {
		MeshData mesh = builder.build();
		builder = null;
		setTranslation(0, 0, 0);
		if (mesh == null) return;
		RenderSystem.setShader(textured ? GameRenderer::getPositionTexColorShader : GameRenderer::getPositionColorShader);
		BufferUploader.drawWithShader(mesh);
	}
}

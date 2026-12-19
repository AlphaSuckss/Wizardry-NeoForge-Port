package com.teamwizardry.wizardry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** The sky of the Underworld. */
public class UnderworldEffects extends DimensionSpecialEffects {
	public static final ResourceLocation ID = Wizardry.location("underworld");
	private static final Vec3 FOG = new Vec3(0.1, 0.1, 0.2);
	private static final ResourceLocation SIDES = Wizardry.location("textures/misc/underworld_sky.png");
	private static final ResourceLocation TOP = Wizardry.location("textures/misc/underworld_sky_top.png");
	private static final ResourceLocation BOTTOM = Wizardry.location("textures/misc/underworld_sky_bottom.png");

	public UnderworldEffects() {
		super(Float.NaN, false, SkyType.NONE, false, false);
	}

	@Override
	public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
		return FOG;
	}

	@Override
	public boolean isFoggyAt(int x, int z) {
		return false;
	}

	@Override
	public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f modelView, Matrix4f projection) {
		return true;
	}

	@Override
	public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture light, double camX, double camY, double camZ) {
		return true;
	}

	@Override
	public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
		PoseStack pose = new PoseStack();
		pose.last().pose().set(modelView);
		GlStateManager.within(pose, null, LightTexture.FULL_BRIGHT, () -> {
			GlStateManager.disableCull();
			GlStateManager.disableBlend();
			GlStateManager.depthMask(false);
			for (int i = 0; i < 6; i++) {
				GlStateManager.pushMatrix();
				GlStateManager.bindTexture(i == 0 ? BOTTOM : i == 3 ? TOP : SIDES);
				switch (i) {
					case 1 -> GlStateManager.rotate(90, 1, 0, 0);
					case 2 -> {
						GlStateManager.rotate(-90, 1, 0, 0);
						GlStateManager.rotate(180, 0, 1, 0);
					}
					case 3 -> GlStateManager.rotate(180, 1, 0, 0);
					case 4 -> {
						GlStateManager.rotate(90, 0, 0, 1);
						GlStateManager.rotate(270, 0, 1, 0);
					}
					case 5 -> {
						GlStateManager.rotate(-90, 0, 0, 1);
						GlStateManager.rotate(-270, 0, 1, 0);
					}
				}
				BufferBuilder buffer = Tessellator.getInstance().getBuffer();
				buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
				buffer.pos(-100, -100, -100).tex(0, 0).endVertex();
				buffer.pos(-100, -100, 100).tex(0, 1).endVertex();
				buffer.pos(100, -100, 100).tex(1, 1).endVertex();
				buffer.pos(100, -100, -100).tex(1, 0).endVertex();
				Tessellator.getInstance().draw();
				GlStateManager.popMatrix();
			}
			GlStateManager.depthMask(true);
			GlStateManager.enableCull();
		});
		return true;
	}
}

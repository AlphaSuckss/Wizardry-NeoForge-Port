package com.teamwizardry.wizardry.lib.features.particle;

import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4fStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class ParticleRenderManager {
	public static final int MAX_PARTICLES = 10000;

	private static final Map<ParticleRenderLayer, List<ParticleBase>> LAYERS = new EnumMap<>(ParticleRenderLayer.class);
	private static final List<ParticleBase> QUEUED = new ArrayList<>();
	private static ShaderInstance shader;

	static {
		for (ParticleRenderLayer layer : ParticleRenderLayer.values()) LAYERS.put(layer, new ArrayList<>());
	}

	private ParticleRenderManager() {
	}

	public static void spawn(ParticleBase particle) {
		QUEUED.add(particle);
	}

	public static int count() {
		int count = QUEUED.size();
		for (List<ParticleBase> list : LAYERS.values()) count += list.size();
		return count;
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Pre event) {
		if (Minecraft.getInstance().isPaused()) return;
		for (List<ParticleBase> list : LAYERS.values()) {
			list.removeIf(particle -> !particle.isAlive());
			list.forEach(ParticleBase::onUpdate);
		}
	}

	@SubscribeEvent
	public static void unload(LevelEvent.Unload event) {
		if (event.getLevel().isClientSide()) clear();
	}

	private static void clear() {
		QUEUED.clear();
		LAYERS.values().forEach(List::clear);
		ParticleSpawner.clear();
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shader == null) return;
		for (ParticleBase particle : QUEUED) LAYERS.get(particle.getLayer()).add(particle);
		QUEUED.clear();

		Minecraft mc = Minecraft.getInstance();
		ParticleView view = new ParticleView(event.getCamera(), event.getModelViewMatrix(), event.getProjectionMatrix());
		float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);

		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		modelView.identity();
		modelView.mul(event.getModelViewMatrix());
		RenderSystem.applyModelViewMatrix();
		mc.gameRenderer.lightTexture().turnOnLightLayer();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();

		for (Map.Entry<ParticleRenderLayer, List<ParticleBase>> entry : LAYERS.entrySet()) {
			if (entry.getValue().isEmpty()) continue;
			if (entry.getKey() == ParticleRenderLayer.ADDITIVE)
				RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
			else RenderSystem.defaultBlendFunc();
			RenderSystem.setShader(() -> shader);
			RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
			BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
			for (ParticleBase particle : entry.getValue())
				particle.render(buffer, view, partialTicks);
			MeshData mesh = buffer.build();
			if (mesh != null) BufferUploader.drawWithShader(mesh);
		}

		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
		mc.gameRenderer.lightTexture().turnOffLightLayer();
		modelView.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}

	@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class Shaders {
		/** Live particles know where their sprites were. */
		@SubscribeEvent
		public static void onStitched(TextureAtlasStitchedEvent event) {
			if (event.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS)) clear();
		}

		/** Vanilla's particle shader throws away anything fainter than 10% opacity, which would cut off the soft glows. */
		@SubscribeEvent
		public static void register(RegisterShadersEvent event) throws IOException {
			event.registerShader(new ShaderInstance(event.getResourceProvider(), Wizardry.location("particle"), DefaultVertexFormat.PARTICLE), s -> shader = s);
		}
	}
}

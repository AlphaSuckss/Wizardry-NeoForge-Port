package com.teamwizardry.wizardry.client.core.renderer;

import net.neoforged.neoforge.event.level.LevelEvent;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.features.sprite.Sprite;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

import java.util.LinkedHashMap;
import java.util.Map;

/** Red lights where a multiblock has a wrong block. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class StructureErrorRenderer {
	private static final int LIFETIME = 100;
	private static final Sprite PARTICLE = new Sprite(Wizardry.location("textures/particles/sparkle_blurred.png"));
	private static final Map<BlockPos, Integer> ERRORS = new LinkedHashMap<>();

	private StructureErrorRenderer() {
	}

	public static void addError(BlockPos pos) {
		ERRORS.putIfAbsent(pos.immutable(), LIFETIME);
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (Minecraft.getInstance().isPaused()) return;
		ERRORS.replaceAll((pos, ticks) -> ticks - 1);
		ERRORS.values().removeIf(ticks -> ticks <= 0);
	}

	@SubscribeEvent
	public static void unload(LevelEvent.Unload event) {
		if (event.getLevel().isClientSide()) ERRORS.clear();
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (ERRORS.isEmpty()) return;
		GlStateManager.inWorld(event, () -> {
			GlStateManager.disableDepth();
			GlStateManager.disableCull();
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
			PARTICLE.bind();
			ERRORS.forEach((pos, ticks) -> GlStateManager.at(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, () -> {
				GlStateManager.faceCamera();
				GlStateManager.color(1, 0, 0, Math.max(0, Mth.sin((1 - (float) ticks / LIFETIME) * Mth.PI)));
				PARTICLE.draw(0, -0.25f, -0.25f, 0.5f, 0.5f);
			}));
		});
	}
}

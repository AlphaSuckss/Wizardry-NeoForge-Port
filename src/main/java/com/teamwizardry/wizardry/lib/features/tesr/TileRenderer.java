package com.teamwizardry.wizardry.lib.features.tesr;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Runs a {@link TileRenderHandler} for every block entity of a type, with fixed-function style drawing. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public class TileRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
	private static final Set<TileRenderer<?>> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());
	private static int ticks;

	private final Function<T, TileRenderHandler<? super T>> factory;
	private final Map<T, TileRenderHandler<? super T>> handlers = new HashMap<>();

	public TileRenderer(Function<T, TileRenderHandler<? super T>> factory) {
		this.factory = factory;
		RENDERERS.add(this);
	}

	/** The handlers know their block entities, so these would never go away on their own. */
	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (++ticks % 100 == 0) for (TileRenderer<?> renderer : RENDERERS) renderer.handlers.keySet().removeIf(BlockEntity::isRemoved);
	}

	@SubscribeEvent
	public static void unload(LevelEvent.Unload event) {
		if (event.getLevel().isClientSide()) for (TileRenderer<?> renderer : RENDERERS) renderer.handlers.clear();
	}

	private TileRenderHandler<? super T> handler(T tile) {
		return handlers.computeIfAbsent(tile, factory);
	}

	@Override
	public void render(T tile, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
		GlStateManager.within(poseStack, buffers, light, () -> handler(tile).render(partialTicks, -1, 1));
	}

	@Override
	public AABB getRenderBoundingBox(T tile) {
		return handler(tile).getBounds();
	}

	@Override
	public int getViewDistance() {
		return 64;
	}
}

package com.teamwizardry.wizardry.client.render.entity;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.minecraft.world.entity.Entity;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Comparator;
import java.util.List;

@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class RenderFairy {
	private static final List<EntityFairy> FAIRIES = new ArrayList<>();

	private RenderFairy() {
	}

	/** Looking for them in every frame would take longer than drawing them. */
	@SubscribeEvent
	public static void findFairies(ClientTickEvent.Post event) {
		FAIRIES.clear();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) for (Entity entity : mc.level.entitiesForRendering()) if (entity instanceof EntityFairy fairy) FAIRIES.add(fairy);
	}

	@SubscribeEvent
	public static void renderFairies(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Vec3 camera = event.getCamera().getPosition();
		List<EntityFairy> fairies = new ArrayList<>();
		for (EntityFairy fairy : FAIRIES) if (fairy.level() == mc.level && !fairy.isInvisible() && !fairy.isRemoved()) fairies.add(fairy);
		if (fairies.isEmpty()) return;
		fairies.sort(Comparator.comparingDouble((EntityFairy fairy) -> fairy.distanceToSqr(camera)).reversed());
		float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		GlStateManager.aroundCamera(event, () -> {
			for (EntityFairy fairy : fairies) {
				FairyData data = fairy.getDataFairy();
				if (data == null) continue;
				Vec3 pos = fairy.getPosition(partialTicks).add(0, data.isDepressed ? fairy.getBbHeight() : 0, 0);
				data.render(fairy.level(), pos, pos.subtract(fairy.getDeltaMovement()), camera);
			}
		});
	}
}

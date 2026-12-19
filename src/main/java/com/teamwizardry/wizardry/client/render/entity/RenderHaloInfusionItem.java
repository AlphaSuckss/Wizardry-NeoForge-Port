package com.teamwizardry.wizardry.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.common.entity.EntityHaloInfusionItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class RenderHaloInfusionItem extends EntityRenderer<EntityHaloInfusionItem> {
	private final ItemRenderer items;

	public RenderHaloInfusionItem(EntityRendererProvider.Context context) {
		super(context);
		items = context.getItemRenderer();
	}

	@Override
	public void render(EntityHaloInfusionItem entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
		ItemStack stack = entity.getHaloInfusionItem().getStack();
		if (stack.isEmpty() || entity.getAltar() == null || entity.getAltar().getHalo().isEmpty()) return;
		Vec3 toCamera = entityRenderDispatcher.camera.getPosition().subtract(entity.position().add(0, entity.getBbHeight(), 0));
		Vec3 offset = toCamera.normalize().scale(0.5);

		pose.pushPose();
		pose.translate(offset.x, offset.y / 2 + 0.5, offset.z);
		pose.scale(0.4f, 0.4f, 0.4f);
		pose.mulPose(entityRenderDispatcher.cameraOrientation());
		items.renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
		pose.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(EntityHaloInfusionItem entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}

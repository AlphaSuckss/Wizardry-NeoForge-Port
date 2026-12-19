package com.teamwizardry.wizardry.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.common.item.ItemHalo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Halos have their own layer. Without this they would also be drawn as a flat item on the head. */
@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerMixin {
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
	private void wizardry$skipHalo(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTicks, float age, float headYaw, float headPitch, CallbackInfo ci) {
		if (entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ItemHalo) ci.cancel();
	}
}

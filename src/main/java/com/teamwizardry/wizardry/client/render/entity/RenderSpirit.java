package com.teamwizardry.wizardry.client.render.entity;

import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.common.entity.EntitySpirit;
import com.teamwizardry.wizardry.common.entity.EntitySpiritBlight;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** Draws the body and arms of a spirit. */
public class RenderSpirit<T extends EntitySpirit> extends MobRenderer<T, RenderSpirit.SpiritModel<T>> {
	private static final ResourceLocation TEXTURE = Wizardry.location("textures/entity/spirit_wight.png");

	public RenderSpirit(EntityRendererProvider.Context context) {
		super(context, new SpiritModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 32).bakeRoot()), 0);
	}

	@Override
	public ResourceLocation getTextureLocation(T entity) {
		return TEXTURE;
	}

	@Override
	protected boolean shouldShowName(T entity) {
		return false;
	}

	@Override
	protected int getBlockLightLevel(T entity, BlockPos pos) {
		return 15;
	}

	public static class SpiritModel<T extends EntitySpirit> extends HumanoidModel<T> {
		private double offsetX, offsetY, offsetZ;

		public SpiritModel(ModelPart root) {
			super(root, RenderType::entityTranslucent);
			head.visible = hat.visible = leftLeg.visible = rightLeg.visible = false;
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
			offsetX = offsetY = offsetZ = 0;
			if (!(entity instanceof EntitySpiritBlight)) return;
			// Blights are somewhere else all the time.
			RandUtilSeed seed = new RandUtilSeed(entity.getEntityData().get(EntitySpiritBlight.DATA_SHIFT_SEED) + 1);
			offsetX = seed.nextDouble(-3, 3) + RandUtil.nextFloat() * 0.05;
			offsetY = seed.nextDouble(-3, 3) + RandUtil.nextFloat() * 0.05;
			offsetZ = seed.nextDouble(-3, 3) + RandUtil.nextFloat() * 0.05;
		}

		@Override
		public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
			pose.pushPose();
			pose.translate(offsetX, offsetY, offsetZ);
			super.renderToBuffer(pose, buffer, light, overlay, FastColor.ARGB32.color(230, color));
			pose.popPose();
		}
	}
}

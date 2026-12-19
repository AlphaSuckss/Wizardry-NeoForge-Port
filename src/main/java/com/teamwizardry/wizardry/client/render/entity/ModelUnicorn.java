package com.teamwizardry.wizardry.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamwizardry.wizardry.common.entity.EntityUnicorn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/** Based on the old vanilla horse. */
public class ModelUnicorn extends EntityModel<EntityUnicorn> {
	private final ModelPart upperMouth = box(24, 18, -2, -10, -7, 4, 3, 6, 0, 3.95f, -10, 0.5235988f, Map.of());
	private final ModelPart lowerMouth = box(24, 27, -2, -7, -6.5f, 4, 2, 5, 0, 4, -10, 0.5235988f, Map.of());
	private final ModelPart horn = box(124, 0, -0.5f, -15, 2, 1, 5, 1, 0, 0, 0, 0, Map.of());
	private final ModelPart head = box(0, 0, -2.5f, -10, -1.5f, 5, 5, 7, 0, 4, -10, 0, Map.of("upper_mouth", upperMouth, "lower_mouth", lowerMouth));
	private final ModelPart horseLeftEar = box(0, 0, 0.45f, -12, 4, 2, 3, 1, 0, 4, -10, 0.5235988f, Map.of());
	private final ModelPart horseRightEar = box(0, 0, -2.45f, -12, 4, 2, 3, 1, 0, 4, -10, 0.5235988f, Map.of());
	private final ModelPart neck = box(0, 12, -2.05f, -9.8f, -2, 4, 14, 8, 0, 4, -10, 0.5235988f, Map.of());
	private final ModelPart mane = box(58, 0, -1, -11.5f, 5, 2, 16, 4, 0, 4, -10, 0.5235988f, Map.of());
	private final ModelPart body = box(0, 34, -5, -8, -19, 10, 10, 24, 0, 11, 9, 0, Map.of());
	private final ModelPart tailBase = box(44, 0, -1, -1, 0, 2, 2, 3, 0, 3, 14, -1.134464f, Map.of());
	private final ModelPart tailMiddle = box(38, 7, -1.5f, -2, 3, 3, 4, 7, 0, 3, 14, -1.134464f, Map.of());
	private final ModelPart tailTip = box(24, 3, -1.5f, -4.5f, 9, 3, 4, 7, 0, 3, 14, -1.40215f, Map.of());
	private final ModelPart backLeftLeg = box(78, 29, -2.5f, -2, -2.5f, 4, 9, 5, 4, 9, 11, 0, Map.of());
	private final ModelPart backLeftShin = box(78, 43, -2, 0, -1.5f, 3, 5, 3, 4, 16, 11, 0, Map.of());
	private final ModelPart backLeftHoof = box(78, 51, -2.5f, 5.1f, -2, 4, 3, 4, 4, 16, 11, 0, Map.of());
	private final ModelPart backRightLeg = box(96, 29, -1.5f, -2, -2.5f, 4, 9, 5, -4, 9, 11, 0, Map.of());
	private final ModelPart backRightShin = box(96, 43, -1, 0, -1.5f, 3, 5, 3, -4, 16, 11, 0, Map.of());
	private final ModelPart backRightHoof = box(96, 51, -1.5f, 5.1f, -2, 4, 3, 4, -4, 16, 11, 0, Map.of());
	private final ModelPart frontLeftLeg = box(44, 29, -1.9f, -1, -2.1f, 3, 8, 4, 4, 9, -8, 0, Map.of());
	private final ModelPart frontLeftShin = box(44, 41, -1.9f, 0, -1.6f, 3, 5, 3, 4, 16, -8, 0, Map.of());
	private final ModelPart frontLeftHoof = box(44, 51, -2.4f, 5.1f, -2.1f, 4, 3, 4, 4, 16, -8, 0, Map.of());
	private final ModelPart frontRightLeg = box(60, 29, -1.1f, -1, -2.1f, 3, 8, 4, -4, 9, -8, 0, Map.of());
	private final ModelPart frontRightShin = box(60, 41, -1.1f, 0, -1.6f, 3, 5, 3, -4, 16, -8, 0, Map.of());
	private final ModelPart frontRightHoof = box(60, 51, -1.6f, 5.1f, -2.1f, 4, 3, 4, -4, 16, -8, 0, Map.of());
	private final List<ModelPart> parts = List.of(horn, head, horseLeftEar, horseRightEar, neck, mane, body, tailBase, tailMiddle, tailTip, backLeftLeg, backLeftShin, backLeftHoof, backRightLeg, backRightShin, backRightHoof, frontLeftLeg, frontLeftShin, frontLeftHoof, frontRightLeg, frontRightShin, frontRightHoof);

	private static ModelPart box(int u, int v, float x, float y, float z, int width, int height, int depth, float pivotX, float pivotY, float pivotZ, float xRot, Map<String, ModelPart> children) {
		ModelPart.Cube cube = new ModelPart.Cube(u, v, x, y, z, width, height, depth, 0, 0, 0, false, 128, 128, EnumSet.allOf(Direction.class));
		ModelPart part = new ModelPart(List.of(cube), children);
		part.setPos(pivotX, pivotY, pivotZ);
		part.xRot = xRot;
		return part;
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
		for (ModelPart part : parts) part.render(pose, buffer, light, overlay, color);
	}

	@Override
	public void setupAnim(EntityUnicorn unicorn, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
	}

	private static float turn(float from, float to, float amount) {
		return Mth.rotLerp(amount, from, to);
	}

	@Override
	public void prepareMobModel(EntityUnicorn unicorn, float limbSwing, float limbSwingAmount, float partialTickTime) {
		float f = turn(unicorn.yBodyRotO, unicorn.yBodyRot, partialTickTime);
		float f1 = turn(unicorn.yHeadRotO, unicorn.yHeadRot, partialTickTime);
		float f2 = unicorn.xRotO + (unicorn.getXRot() - unicorn.xRotO) * partialTickTime;
		float f3 = f1 - f;
		float f4 = f2 * 0.017453292F;

		if (f3 > 20.0F) {
			f3 = 20.0F;
		}

		if (f3 < -20.0F) {
			f3 = -20.0F;
		}

		if (limbSwingAmount > 0.2F) {
			f4 += Mth.cos(limbSwing * 0.4F) * 0.15F * limbSwingAmount;
		}

				float f6 = 0;
		float f7 = 1.0F - f6;
		float f8 = 0;
		boolean flag = false;
		float f9 = (float) unicorn.tickCount + partialTickTime;
		float f10 = Mth.cos(limbSwing * 0.6662F + (float) Math.PI);
		float f11 = f10 * 0.8F * limbSwingAmount;
		head.y = 4.0F;
		head.z = -10.0F;
		horn.y = 4.0F;
		horn.z = -10.0F;
		tailBase.y = 3.0F;
		tailMiddle.z = 14.0F;
		body.xRot = 0.0F;
		head.xRot = 0.5235988F + f4;
		head.yRot = f3 * 0.017453292F;
		head.xRot = f6 * (0.2617994F + f4) + (1.0F - f6) * head.xRot;
		head.yRot = f6 * f3 * 0.017453292F + (1.0F - f6) * head.yRot;
		head.y = f6 * -6.0F + (1.0F - f6) * head.y;
		head.z = f6 * -1.0F + (1.0F - f6) * head.z;
		tailBase.y = f6 * 9.0F + f7 * tailBase.y;
		tailMiddle.z = f6 * 18.0F + f7 * tailMiddle.z;
		body.xRot = f6 * -45.0F * 0.017453292F + f7 * body.xRot;
		horn.y = head.y;
		horseLeftEar.y = head.y;
		horseRightEar.y = head.y;
		neck.y = head.y;
		upperMouth.y = 0.02F;
		lowerMouth.y = 0.0F;
		mane.y = head.y;
		horn.z = head.z;
		horseLeftEar.z = head.z;
		horseRightEar.z = head.z;
		neck.z = head.z;
		upperMouth.z = 0.02F - f8;
		lowerMouth.z = f8;
		mane.z = head.z;
		horn.xRot = head.xRot;
		horseLeftEar.xRot = head.xRot;
		horseRightEar.xRot = head.xRot;
		neck.xRot = head.xRot;
		upperMouth.xRot = -0.09424778F * f8;
		lowerMouth.xRot = 0.15707964F * f8;
		mane.xRot = head.xRot;
		horseLeftEar.yRot = head.yRot;
		horseRightEar.yRot = head.yRot;
		neck.yRot = head.yRot;
		upperMouth.yRot = 0.0F;
		lowerMouth.yRot = 0.0F;
		mane.yRot = head.yRot;
		float f12;
		float f15 = 0.2617994F * f6;
		float f16 = Mth.cos(f9 * 0.6F + (float) Math.PI);
		frontLeftLeg.y = -2.0F * f6 + 9.0F * f7;
		frontLeftLeg.z = -2.0F * f6 + -8.0F * f7;
		frontRightLeg.y = frontLeftLeg.y;
		frontRightLeg.z = frontLeftLeg.z;
		backLeftShin.y = backLeftLeg.y + Mth.sin(((float) Math.PI / 2F) + f15 + f7 * -f10 * 0.5F * limbSwingAmount) * 7.0F;
		backLeftShin.z = backLeftLeg.z + Mth.cos(((float) Math.PI * 3F / 2F) + f15 + f7 * -f10 * 0.5F * limbSwingAmount) * 7.0F;
		backRightShin.y = backRightLeg.y + Mth.sin(((float) Math.PI / 2F) + f15 + f7 * f10 * 0.5F * limbSwingAmount) * 7.0F;
		backRightShin.z = backRightLeg.z + Mth.cos(((float) Math.PI * 3F / 2F) + f15 + f7 * f10 * 0.5F * limbSwingAmount) * 7.0F;
		float f17 = (-1.0471976F + f16) * f6 + f11 * f7;
		float f18 = (-1.0471976F + -f16) * f6 + -f11 * f7;
		frontLeftShin.y = frontLeftLeg.y + Mth.sin(((float) Math.PI / 2F) + f17) * 7.0F;
		frontLeftShin.z = frontLeftLeg.z + Mth.cos(((float) Math.PI * 3F / 2F) + f17) * 7.0F;
		frontRightShin.y = frontRightLeg.y + Mth.sin(((float) Math.PI / 2F) + f18) * 7.0F;
		frontRightShin.z = frontRightLeg.z + Mth.cos(((float) Math.PI * 3F / 2F) + f18) * 7.0F;
		backLeftLeg.xRot = f15 + -f10 * 0.5F * limbSwingAmount * f7;
		backLeftShin.xRot = -0.08726646F * f6 + (-f10 * 0.5F * limbSwingAmount - Math.max(0.0F, f10 * 0.5F * limbSwingAmount)) * f7;
		backLeftHoof.xRot = backLeftShin.xRot;
		backRightLeg.xRot = f15 + f10 * 0.5F * limbSwingAmount * f7;
		backRightShin.xRot = -0.08726646F * f6 + (f10 * 0.5F * limbSwingAmount - Math.max(0.0F, -f10 * 0.5F * limbSwingAmount)) * f7;
		backRightHoof.xRot = backRightShin.xRot;
		frontLeftLeg.xRot = f17;
		frontLeftShin.xRot = (frontLeftLeg.xRot + (float) Math.PI * Math.max(0.0F, 0.2F + f16 * 0.2F)) * f6 + (f11 + Math.max(0.0F, f10 * 0.5F * limbSwingAmount)) * f7;
		frontLeftHoof.xRot = frontLeftShin.xRot;
		frontRightLeg.xRot = f18;
		frontRightShin.xRot = (frontRightLeg.xRot + (float) Math.PI * Math.max(0.0F, 0.2F - f16 * 0.2F)) * f6 + (-f11 + Math.max(0.0F, -f10 * 0.5F * limbSwingAmount)) * f7;
		frontRightHoof.xRot = frontRightShin.xRot;
		backLeftHoof.y = backLeftShin.y;
		backLeftHoof.z = backLeftShin.z;
		backRightHoof.y = backRightShin.y;
		backRightHoof.z = backRightShin.z;
		frontLeftHoof.y = frontLeftShin.y;
		frontLeftHoof.z = frontLeftShin.z;
		frontRightHoof.y = frontRightShin.y;
		frontRightHoof.z = frontRightShin.z;

		f12 = -1.3089F + limbSwingAmount * 1.5F;

		if (f12 > 0.0F) {
			f12 = 0.0F;
		}

		if (flag) {
			tailBase.yRot = Mth.cos(f9 * 0.7F);
			f12 = 0.0F;
		} else {
			tailBase.yRot = 0.0F;
		}

		tailMiddle.yRot = tailBase.yRot;
		tailTip.yRot = tailBase.yRot;
		tailMiddle.y = tailBase.y;
		tailTip.y = tailBase.y;
		tailMiddle.z = tailBase.z;
		tailTip.z = tailBase.z;
		tailBase.xRot = f12;
		tailMiddle.xRot = f12;
		tailTip.xRot = -0.2618F + f12;
	}
}

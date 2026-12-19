package com.teamwizardry.wizardry.client.render.entity;

import com.teamwizardry.wizardry.common.entity.EntityBackupZombie;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class RenderSummonZombie extends HumanoidMobRenderer<EntityBackupZombie, RenderSummonZombie.ZombieModel> {
	private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");

	public RenderSummonZombie(EntityRendererProvider.Context context) {
		super(context, new ZombieModel(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
		addLayer(new HumanoidArmorLayer<>(this, new ZombieModel(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)), new ZombieModel(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)), context.getModelManager()));
	}

	@Override
	public ResourceLocation getTextureLocation(EntityBackupZombie entity) {
		return TEXTURE;
	}

	public static class ZombieModel extends AbstractZombieModel<EntityBackupZombie> {
		public ZombieModel(ModelPart root) {
			super(root);
		}

		@Override
		public boolean isAggressive(EntityBackupZombie zombie) {
			return zombie.isArmsRaised();
		}
	}
}

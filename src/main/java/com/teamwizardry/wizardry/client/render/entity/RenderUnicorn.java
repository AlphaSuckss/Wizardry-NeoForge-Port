package com.teamwizardry.wizardry.client.render.entity;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.entity.EntityUnicorn;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderUnicorn extends MobRenderer<EntityUnicorn, ModelUnicorn> {
	private static final ResourceLocation TEXTURE = Wizardry.location("textures/entity/unicorn.png");

	public RenderUnicorn(EntityRendererProvider.Context context) {
		super(context, new ModelUnicorn(), 0.75f);
	}

	@Override
	public ResourceLocation getTextureLocation(EntityUnicorn entity) {
		return TEXTURE;
	}
}

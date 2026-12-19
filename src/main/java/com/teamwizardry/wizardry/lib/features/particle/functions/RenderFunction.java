package com.teamwizardry.wizardry.lib.features.particle.functions;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamwizardry.wizardry.lib.features.particle.ParticleView;
import com.teamwizardry.wizardry.lib.features.particle.ParticleRenderLayer;

public abstract class RenderFunction {
	private final ParticleRenderLayer layer;

	protected RenderFunction(ParticleRenderLayer layer) {
		this.layer = layer;
	}

	public ParticleRenderLayer getLayer() {
		return layer;
	}

	/** Draws a particle at a place relative to the camera. The colour is ARGB. */
	public abstract void render(VertexConsumer buffer, ParticleView view, float x, float y, float z, float scale, float rotation, int color, int light);
}

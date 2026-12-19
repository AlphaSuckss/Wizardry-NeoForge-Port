package com.teamwizardry.wizardry.lib.features.sprite;

import net.minecraft.resources.ResourceLocation;

/** A texture with several sprites on it. */
public class Texture {
	private final ResourceLocation location;
	private final int width;
	private final int height;

	public Texture(ResourceLocation location, int width, int height) {
		this.location = location;
		this.width = width;
		this.height = height;
	}

	public Sprite getSprite(int u, int v, int width, int height) {
		return new Sprite(location, width, height, (float) u / this.width, (float) v / this.height, (float) (u + width) / this.width, (float) (v + height) / this.height);
	}
}

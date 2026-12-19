package com.teamwizardry.wizardry.lib.features.particle.functions;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamwizardry.wizardry.lib.features.particle.ParticleRenderLayer;
import com.teamwizardry.wizardry.lib.features.particle.ParticleView;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** A camera-facing quad with a sprite from the block atlas. */
public class RenderFunctionBasic extends RenderFunction {
	private final ResourceLocation texture;
	private TextureAtlasSprite sprite;

	public RenderFunctionBasic(ResourceLocation texture, boolean flatLayer) {
		super(flatLayer ? ParticleRenderLayer.NORMAL : ParticleRenderLayer.ADDITIVE);
		this.texture = texture;
	}

	@Override
	public void render(VertexConsumer buffer, ParticleView view, float x, float y, float z, float scale, float rotation, int color, int light) {
		if (sprite == null)
			sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);

		float size = 0.1f * scale;
		float cos = rotation == 0 ? size : size * Mth.cos(rotation);
		float sin = rotation == 0 ? 0 : size * Mth.sin(rotation);
		// From the middle to the right and to the top of the particle.
		float rx = view.right.x * cos + view.up.x * sin, ry = view.right.y * cos + view.up.y * sin, rz = view.right.z * cos + view.up.z * sin;
		float ux = view.up.x * cos - view.right.x * sin, uy = view.up.y * cos - view.right.y * sin, uz = view.up.z * cos - view.right.z * sin;
		float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
		buffer.addVertex(x + rx - ux, y + ry - uy, z + rz - uz).setUv(u1, v1).setColor(color).setLight(light);
		buffer.addVertex(x + rx + ux, y + ry + uy, z + rz + uz).setUv(u1, v0).setColor(color).setLight(light);
		buffer.addVertex(x - rx + ux, y - ry + uy, z - rz + uz).setUv(u0, v0).setColor(color).setLight(light);
		buffer.addVertex(x - rx - ux, y - ry - uy, z - rz - uz).setUv(u0, v1).setColor(color).setLight(light);
	}
}

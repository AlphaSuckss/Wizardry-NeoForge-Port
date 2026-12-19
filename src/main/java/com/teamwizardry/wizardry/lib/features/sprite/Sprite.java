package com.teamwizardry.wizardry.lib.features.sprite;

import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** A whole texture, or a part of one. */
public class Sprite implements ISprite {
	private final ResourceLocation texture;
	private final int width;
	private final int height;
	private final float minU, minV, maxU, maxV;

	public Sprite(ResourceLocation texture) {
		this(texture, 16, 16);
	}

	public Sprite(ResourceLocation texture, int width, int height) {
		this(texture, width, height, 0, 0, 1, 1);
	}

	Sprite(ResourceLocation texture, int width, int height, float minU, float minV, float maxU, float maxV) {
		this.texture = texture;
		this.width = width;
		this.height = height;
		this.minU = minU;
		this.minV = minV;
		this.maxU = maxU;
		this.maxV = maxV;
	}

	@Override
	public void bind() {
		GlStateManager.bindTexture(texture);
	}

	/** Uses the bound texture, so call {@link #bind} first. */
	@Override
	public void draw(int frame, float x, float y, float width, float height) {
		Tessellator tessellator = Tessellator.getInstance();
		BufferBuilder buffer = tessellator.getBuffer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
		buffer.pos(x, y + height, 0).tex(minU, maxV).endVertex();
		buffer.pos(x + width, y + height, 0).tex(maxU, maxV).endVertex();
		buffer.pos(x + width, y, 0).tex(maxU, minV).endVertex();
		buffer.pos(x, y, 0).tex(minU, minV).endVertex();
		tessellator.draw();
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return height;
	}
}

package com.teamwizardry.wizardry.lib.features.gui.components;

import com.teamwizardry.wizardry.lib.features.gui.Option;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

public class ComponentRect extends GuiComponent {
	private final Option<ComponentRect, Color> color = new Option<>(Color.WHITE);

	public ComponentRect(int x, int y, int width, int height) {
		super(x, y, width, height);
	}

	public Option<ComponentRect, Color> getColor() {
		return color;
	}

	@Override
	public void drawComponent(Vec2d mousePos, float partialTicks) {
		Color c = color.getValue(this);
		double width = getSize().getXi();
		double height = getSize().getYi();
		Tessellator tessellator = Tessellator.getInstance();
		BufferBuilder buffer = tessellator.getBuffer();
		GlStateManager.disableTexture2D();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		buffer.pos(0, 0, 0).color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()).endVertex();
		buffer.pos(0, height, 0).color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()).endVertex();
		buffer.pos(width, height, 0).color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()).endVertex();
		buffer.pos(width, 0, 0).color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()).endVertex();
		tessellator.draw();
		GlStateManager.enableTexture2D();
	}
}

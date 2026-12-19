package com.teamwizardry.wizardry.lib.features.gui.components;

import com.teamwizardry.wizardry.lib.features.gui.Option;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.features.sprite.ISprite;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;

import javax.annotation.Nullable;
import java.awt.Color;

public class ComponentSprite extends GuiComponent {
	private final Option<ComponentSprite, Color> color = new Option<>(Color.WHITE);
	@Nullable
	private ISprite sprite;

	public ComponentSprite(ISprite sprite, int x, int y) {
		this(sprite, x, y, sprite.getWidth(), sprite.getHeight());
	}

	public ComponentSprite(@Nullable ISprite sprite, int x, int y, int width, int height) {
		super(x, y, width, height);
		this.sprite = sprite;
	}

	public void setSprite(@Nullable ISprite sprite) {
		this.sprite = sprite;
	}

	public Option<ComponentSprite, Color> getColor() {
		return color;
	}

	@Override
	public void drawComponent(Vec2d mousePos, float partialTicks) {
		if (sprite == null) return;
		Color c = color.getValue(this);
		GlStateManager.color(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, c.getAlpha() / 255f);
		sprite.bind();
		sprite.draw(0, 0, 0, getSize().getXi(), getSize().getYi());
	}
}

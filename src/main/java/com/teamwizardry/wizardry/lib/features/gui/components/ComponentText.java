package com.teamwizardry.wizardry.lib.features.gui.components;

import com.teamwizardry.wizardry.lib.features.gui.Option;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.gl.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.awt.Color;
import java.util.List;

public class ComponentText extends GuiComponent {
	private final Option<ComponentText, String> text = new Option<>("");
	private final Option<ComponentText, Color> color = new Option<>(Color.BLACK);
	private final Option<ComponentText, Integer> wrap = new Option<>(-1);
	private final Option<ComponentText, Boolean> shadow = new Option<>(false);
	private final TextAlignH horizontal;
	private final TextAlignV vertical;

	public ComponentText(int x, int y) {
		this(x, y, TextAlignH.LEFT, TextAlignV.TOP);
	}

	public ComponentText(int x, int y, TextAlignH horizontal, TextAlignV vertical) {
		super(x, y);
		this.horizontal = horizontal;
		this.vertical = vertical;
	}

	public Option<ComponentText, String> getText() {
		return text;
	}

	public Option<ComponentText, Color> getColor() {
		return color;
	}

	/** The width at which lines break, or -1 for one line. */
	public Option<ComponentText, Integer> getWrap() {
		return wrap;
	}

	public Option<ComponentText, Boolean> getShadow() {
		return shadow;
	}

	private List<FormattedCharSequence> lines() {
		int width = wrap.getValue(this);
		return Minecraft.getInstance().font.split(FormattedText.of(text.getValue(this)), width < 0 ? Integer.MAX_VALUE : width);
	}

	public int getTextHeight() {
		return lines().size() * Minecraft.getInstance().font.lineHeight;
	}

	@Override
	public void drawComponent(Vec2d mousePos, float partialTicks) {
		Font font = Minecraft.getInstance().font;
		List<FormattedCharSequence> lines = lines();
		int height = lines.size() * font.lineHeight;
		int y = vertical == TextAlignV.MIDDLE ? -height / 2 : vertical == TextAlignV.BOTTOM ? -height : 0;
		for (FormattedCharSequence line : lines) {
			int width = font.width(line);
			int x = horizontal == TextAlignH.CENTER ? -width / 2 : horizontal == TextAlignH.RIGHT ? -width : 0;
			Text.draw(line, x, y, color.getValue(this).getRGB(), shadow.getValue(this));
			y += font.lineHeight;
		}
	}

	public enum TextAlignH {
		LEFT, CENTER, RIGHT
	}

	public enum TextAlignV {
		TOP, MIDDLE, BOTTOM
	}
}

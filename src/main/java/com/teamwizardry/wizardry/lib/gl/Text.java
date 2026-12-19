package com.teamwizardry.wizardry.lib.gl;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Draws text and items at the current {@link GlStateManager} matrix. */
public final class Text {
	private Text() {
	}

	public static void draw(String text, float x, float y, int color) {
		draw(text, x, y, color, false);
	}

	public static void draw(String text, float x, float y, int color, boolean shadow) {
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = GlStateManager.OWN_BUFFERS;
		mc.font.drawInBatch(text, x, y, color, shadow, new Matrix4f(), source, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		source.endBatch();
		GlStateManager.enableBlend();
	}

	public static void draw(FormattedCharSequence text, float x, float y, int color, boolean shadow) {
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = GlStateManager.OWN_BUFFERS;
		mc.font.drawInBatch(text, x, y, color, shadow, new Matrix4f(), source, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		source.endBatch();
		GlStateManager.enableBlend();
	}

	/** Draws lines of text below each other. */
	public static void draw(List<FormattedCharSequence> lines, float x, float y, float step, int color) {
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource source = GlStateManager.OWN_BUFFERS;
		for (int i = 0; i < lines.size(); i++)
			mc.font.drawInBatch(lines.get(i), x, y + i * step, color, false, new Matrix4f(), source, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		source.endBatch();
		GlStateManager.enableBlend();
	}

	/** Draws an item the way inventories do, 16 pixels wide. */
	public static void item(ItemStack stack, int x, int y) {
		Minecraft mc = Minecraft.getInstance();
		GuiGraphics graphics = new GuiGraphics(mc, GlStateManager.OWN_BUFFERS);
		graphics.renderItem(stack, x, y);
		graphics.renderItemDecorations(mc.font, stack, x, y);
		graphics.flush();
		GlStateManager.enableBlend();
		GlStateManager.enableDepth();
	}
}

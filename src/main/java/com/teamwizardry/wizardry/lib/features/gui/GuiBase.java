package com.teamwizardry.wizardry.lib.features.gui;

import com.teamwizardry.wizardry.lib.features.animator.Animator;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponentEvents;
import com.teamwizardry.wizardry.lib.features.gui.components.ComponentVoid;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** A screen made of {@link GuiComponent}s. */
public abstract class GuiBase extends Screen {
	private final int guiWidth;
	private final int guiHeight;
	private final ComponentVoid mainComponents;
	private final ComponentVoid fullscreenComponents;
	private final ComponentVoid scaleWrapper;

	protected GuiBase(int guiWidth, int guiHeight) {
		super(Component.empty());
		Animator.setOwner(this);
		mainComponents = new ComponentVoid(0, 0);
		fullscreenComponents = new ComponentVoid(0, 0);
		scaleWrapper = new ComponentVoid(0, 0);
		this.guiWidth = guiWidth;
		this.guiHeight = guiHeight;
		mainComponents.geometry.shouldCalculateOwnHover = false;
		fullscreenComponents.geometry.shouldCalculateOwnHover = false;
		scaleWrapper.setZIndex(-100000);
		fullscreenComponents.add(scaleWrapper);
		scaleWrapper.add(mainComponents);
		mainComponents.setSize(new Vec2d(guiWidth, guiHeight));
	}

	@Override
	protected void init() {
		super.init();
		Animator.setOwner(this);
		double scale = 1;
		for (int i = 2; i <= 4 && (guiWidth * scale > width || guiHeight * scale > height); i++) scale = 1.0 / i;
		scaleWrapper.setPos(new Vec2d((int) (width / 2.0 - guiWidth * scale / 2), (int) (height / 2.0 - guiHeight * scale / 2)));
		scaleWrapper.setSize(new Vec2d(guiWidth * scale, guiHeight * scale));
		mainComponents.getTransform().setScale(scale);
		fullscreenComponents.setSize(new Vec2d(width, height));
	}

	@Override
	public void removed() {
		super.removed();
		Animator.stop(this);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		super.render(graphics, mouseX, mouseY, partialTicks);
		Vec2d mouse = new Vec2d(mouseX, mouseY);
		fullscreenComponents.geometry.calculateMouseOver(mouse);
		graphics.flush();
		GlStateManager.within(graphics.pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT, () -> {
			GlStateManager.enableBlend();
			fullscreenComponents.render.draw(mouse, partialTicks);
		});
		List<String> tooltip = fullscreenComponents.render.findTooltip();
		if (tooltip != null) {
			graphics.pose().pushPose();
			graphics.pose().translate(0, 0, 400);
			List<FormattedCharSequence> lines = new ArrayList<>();
			for (String line : tooltip) lines.addAll(font.split(FormattedText.of(line), Math.max(120, width / 3)));
			graphics.renderTooltip(font, lines, mouseX, mouseY);
			graphics.pose().popPose();
		}
	}

	/** Drawing gets whole pixels, so clicks need them too: otherwise a plain click looks like a small drag. */
	private static Vec2d wholePixel(double mouseX, double mouseY) {
		return new Vec2d(Math.floor(mouseX), Math.floor(mouseY));
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		fullscreenComponents.guiEventHandler.mouseDown(wholePixel(mouseX, mouseY), EnumMouseButton.getFromCode(button));
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		fullscreenComponents.guiEventHandler.mouseUp(wholePixel(mouseX, mouseY), EnumMouseButton.getFromCode(button));
		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		fullscreenComponents.guiEventHandler.mouseDrag(wholePixel(mouseX, mouseY), EnumMouseButton.getFromCode(button));
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollY != 0) fullscreenComponents.guiEventHandler.mouseWheel(wholePixel(mouseX, mouseY), scrollY > 0 ? GuiComponentEvents.MouseWheelDirection.UP : GuiComponentEvents.MouseWheelDirection.DOWN);
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		if (fullscreenComponents.guiEventHandler.keyPressed(key)) return true;
		if (super.keyPressed(key, scanCode, modifiers)) return true;
		if (!fullscreenComponents.guiEventHandler.isTyping() && minecraft.options.keyInventory.matches(key, scanCode)) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(char character, int modifiers) {
		fullscreenComponents.guiEventHandler.charTyped(character);
		return true;
	}

	@Override
	public void tick() {
		fullscreenComponents.guiEventHandler.tick();
	}

	@Override
	public final boolean isPauseScreen() {
		return doesGuiPauseGame();
	}

	public boolean doesGuiPauseGame() {
		return true;
	}

	public ComponentVoid getMainComponents() {
		return mainComponents;
	}

	public ComponentVoid getFullscreenComponents() {
		return fullscreenComponents;
	}

	public int getGuiWidth() {
		return guiWidth;
	}

	public int getGuiHeight() {
		return guiHeight;
	}
}

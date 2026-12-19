package com.teamwizardry.wizardry.lib.features.gui.component;

import com.teamwizardry.wizardry.lib.features.gui.EnumMouseButton;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

public final class ComponentGuiEventHandler {
	private final GuiComponent component;
	private final boolean[] downInside = new boolean[EnumMouseButton.values().length];

	ComponentGuiEventHandler(GuiComponent component) {
		this.component = component;
	}

	private Vec2d transform(Vec2d mousePos) {
		return component.geometry.transform.applyInverse(mousePos);
	}

	public void tick() {
		component.BUS.fire(new GuiComponentEvents.ComponentTickEvent(component));
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.tick();
	}

	public void mouseDown(Vec2d mousePos, EnumMouseButton button) {
		if (!component.isVisible()) return;
		Vec2d pos = transform(mousePos);
		if (component.BUS.fire(new GuiComponentEvents.MouseDownEvent(component, pos, button)).isCanceled()) return;
		downInside[button.ordinal()] = component.getMouseOver();
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.mouseDown(pos, button);
	}

	public void mouseUp(Vec2d mousePos, EnumMouseButton button) {
		if (!component.isVisible()) return;
		Vec2d pos = transform(mousePos);
		boolean wasDown = downInside[button.ordinal()];
		downInside[button.ordinal()] = false;
		if (component.BUS.fire(new GuiComponentEvents.MouseUpEvent(component, pos, button)).isCanceled()) return;
		if (wasDown && component.getMouseOver()) component.BUS.fire(new GuiComponentEvents.MouseClickEvent(component, pos, button));
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.mouseUp(pos, button);
	}

	public void mouseDrag(Vec2d mousePos, EnumMouseButton button) {
		if (!component.isVisible()) return;
		Vec2d pos = transform(mousePos);
		component.BUS.fire(new GuiComponentEvents.MouseDragEvent(component, pos, button));
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.mouseDrag(pos, button);
	}

	public void mouseWheel(Vec2d mousePos, GuiComponentEvents.MouseWheelDirection direction) {
		if (!component.isVisible()) return;
		Vec2d pos = transform(mousePos);
		if (component.BUS.fire(new GuiComponentEvents.MouseWheelEvent(component, pos, direction)).isCanceled()) return;
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.mouseWheel(pos, direction);
	}

	/** @return whether a component used the key */
	public boolean keyPressed(int key) {
		if (!component.isVisible()) return false;
		if (component.BUS.fire(new GuiComponentEvents.KeyDownEvent(component, key)).isCanceled()) return true;
		for (GuiComponent child : component.getChildren()) if (child.guiEventHandler.keyPressed(key)) return true;
		return false;
	}

	public void charTyped(char character) {
		if (!component.isVisible()) return;
		component.BUS.fire(new GuiComponentEvents.CharTypedEvent(component, character));
		for (GuiComponent child : component.getChildren()) child.guiEventHandler.charTyped(character);
	}

	/** @return whether a text field has the keyboard, so that letters should not close the screen */
	public boolean isTyping() {
		if (component.isVisible() && component.hasTag("typing")) return true;
		for (GuiComponent child : component.getChildren()) if (child.guiEventHandler.isTyping()) return true;
		return false;
	}
}

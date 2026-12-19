package com.teamwizardry.wizardry.lib.features.gui.component;

import com.google.common.collect.Lists;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

import java.util.List;

public final class ComponentGeometryHandler {
	private final GuiComponent component;
	final ComponentTransform transform = new ComponentTransform();
	Vec2d size = Vec2d.ZERO;
	boolean mouseOver;
	private boolean mouseOverNoOcclusion;
	public boolean shouldCalculateOwnHover = true;

	ComponentGeometryHandler(GuiComponent component) {
		this.component = component;
	}

	public boolean getMouseOverNoOcclusion() {
		return mouseOverNoOcclusion;
	}

	boolean contains(Vec2d pos) {
		return pos.x >= 0 && pos.x <= size.x && pos.y >= 0 && pos.y <= size.y;
	}

	/** Finds out which components the mouse is over. One in front hides the ones behind it. */
	public void calculateMouseOver(Vec2d mousePos) {
		component.BUS.fire(new GuiComponentEvents.PreMouseOverEvent(component, mousePos));
		Vec2d pos = transform.applyInverse(mousePos);
		mouseOver = mouseOverNoOcclusion = false;
		if (!component.isVisible() || component.clipping.isClipped(pos)) {
			for (GuiComponent child : component.children) child.geometry.clear();
			return;
		}
		boolean occluded = false;
		for (GuiComponent child : Lists.reverse(List.copyOf(component.children))) {
			child.geometry.calculateMouseOver(pos);
			if (occluded) child.geometry.mouseOver = false;
			if (child.geometry.mouseOver) mouseOver = occluded = true;
			if (child.geometry.mouseOverNoOcclusion) mouseOverNoOcclusion = true;
		}
		if (shouldCalculateOwnHover && contains(pos)) mouseOver = mouseOverNoOcclusion = true;
	}

	private void clear() {
		mouseOver = mouseOverNoOcclusion = false;
		for (GuiComponent child : component.children) child.geometry.clear();
	}
}

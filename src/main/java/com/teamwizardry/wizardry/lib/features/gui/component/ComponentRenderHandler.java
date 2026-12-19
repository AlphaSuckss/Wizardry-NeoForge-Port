package com.teamwizardry.wizardry.lib.features.gui.component;

import com.google.common.collect.Lists;
import com.teamwizardry.wizardry.lib.features.animator.Animator;
import com.teamwizardry.wizardry.lib.features.gui.Option;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;

import javax.annotation.Nullable;
import java.util.List;

public final class ComponentRenderHandler {
	private final GuiComponent component;
	private final Option<GuiComponent, List<String>> tooltip = new Option<>(null);
	private boolean wasMouseOver;
	@Nullable
	private Animator animator;

	ComponentRenderHandler(GuiComponent component) {
		this.component = component;
	}

	public Option<GuiComponent, List<String>> getTooltip() {
		return tooltip;
	}

	public Animator getAnimator() {
		if (animator == null) animator = component.getParent() != null ? component.getParent().render.getAnimator() : new Animator();
		return animator;
	}

	public void draw(Vec2d mousePos, float partialTicks) {
		component.clean();
		if (!component.isVisible()) return;
		Vec2d pos = component.geometry.transform.applyInverse(mousePos);
		if (wasMouseOver != component.getMouseOver()) {
			wasMouseOver = component.getMouseOver();
			if (wasMouseOver) component.BUS.fire(new GuiComponentEvents.MouseInEvent(component, pos));
			else component.BUS.fire(new GuiComponentEvents.MouseOutEvent(component, pos));
		}

		GlStateManager.pushMatrix();
		component.geometry.transform.glApply();
		component.clipping.push();
		component.BUS.fire(new GuiComponentEvents.PreDrawEvent(component, pos, partialTicks));
		reset();
		component.drawComponent(pos, partialTicks);
		reset();
		for (GuiComponent child : component.getChildren()) child.render.draw(pos, partialTicks);
		component.BUS.fire(new GuiComponentEvents.PostDrawEvent(component, pos, partialTicks));
		component.clipping.pop();
		GlStateManager.popMatrix();
	}

	private static void reset() {
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** @return the tooltip of the frontmost component under the mouse that has one */
	@Nullable
	public List<String> findTooltip() {
		if (!component.isVisible()) return null;
		for (GuiComponent child : Lists.reverse(List.copyOf(component.children))) {
			List<String> found = child.render.findTooltip();
			if (found != null) return found;
		}
		List<String> own = component.getMouseOver() ? tooltip.getValue(component) : null;
		return own == null || own.isEmpty() ? null : own;
	}
}

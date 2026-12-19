package com.teamwizardry.wizardry.lib.features.gui.mixin;

import com.teamwizardry.wizardry.lib.features.gui.EnumMouseButton;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponentEvents;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

import java.util.function.UnaryOperator;

/** Lets the mouse drag a component around. */
public final class DragMixin {
	private EnumMouseButton mouseDown;
	private Vec2d dragOffset = Vec2d.ZERO;

	public DragMixin(GuiComponent component, UnaryOperator<Vec2d> constraints) {
		component.BUS.hook(GuiComponentEvents.MouseDownEvent.class, event -> {
			if (mouseDown != null || !component.getMouseOver() || component.BUS.fire(new DragPickupEvent(component, event.getButton())).isCanceled()) return;
			mouseDown = event.getButton();
			dragOffset = component.transformToParentContext(event.getMousePos()).sub(component.getPos());
			event.cancel();
		});
		component.BUS.hook(GuiComponentEvents.MouseUpEvent.class, event -> {
			if (mouseDown != event.getButton() || component.BUS.fire(new DragDropEvent(component, event.getButton())).isCanceled()) return;
			mouseDown = null;
			event.cancel();
		});
		component.BUS.hook(GuiComponentEvents.PreMouseOverEvent.class, event -> {
			if (mouseDown == null) return;
			Vec2d pos = constraints.apply(event.getParentMousePos().sub(dragOffset));
			if (!pos.equals(component.getPos())) component.setPos(component.BUS.fire(new DragMoveEvent(component, mouseDown, component.getPos(), pos)).newPos);
		});
	}

	public void setDragOffset(Vec2d dragOffset) {
		this.dragOffset = dragOffset;
	}

	public void setMouseDown(EnumMouseButton mouseDown) {
		this.mouseDown = mouseDown;
	}

	private static abstract class DragEvent extends GuiComponentEvents.ComponentEvent {
		private final EnumMouseButton button;

		private DragEvent(GuiComponent component, EnumMouseButton button) {
			super(component);
			this.button = button;
		}

		public EnumMouseButton getButton() {
			return button;
		}
	}

	public static final class DragPickupEvent extends DragEvent {
		DragPickupEvent(GuiComponent component, EnumMouseButton button) {
			super(component, button);
		}
	}

	public static final class DragDropEvent extends DragEvent {
		DragDropEvent(GuiComponent component, EnumMouseButton button) {
			super(component, button);
		}
	}

	public static final class DragMoveEvent extends DragEvent {
		private final Vec2d pos;
		private Vec2d newPos;

		DragMoveEvent(GuiComponent component, EnumMouseButton button, Vec2d pos, Vec2d newPos) {
			super(component, button);
			this.pos = pos;
			this.newPos = newPos;
		}

		/** Where the component is before this move. */
		public Vec2d getPos() {
			return pos;
		}

		public void setNewPos(Vec2d newPos) {
			this.newPos = newPos;
		}
	}
}

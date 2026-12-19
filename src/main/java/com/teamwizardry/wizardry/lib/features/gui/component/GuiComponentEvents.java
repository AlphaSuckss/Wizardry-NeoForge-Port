package com.teamwizardry.wizardry.lib.features.gui.component;

import com.teamwizardry.wizardry.lib.features.gui.EnumMouseButton;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.features.eventbus.Event;

public final class GuiComponentEvents {
	private GuiComponentEvents() {
	}

	public static abstract class ComponentEvent extends Event {
		public final GuiComponent component;

		protected ComponentEvent(GuiComponent component) {
			this.component = component;
		}
	}

	private static abstract class PositionEvent extends ComponentEvent {
		private final Vec2d mousePos;

		private PositionEvent(GuiComponent component, Vec2d mousePos) {
			super(component);
			this.mousePos = mousePos;
		}

		public Vec2d getMousePos() {
			return mousePos;
		}
	}

	private static abstract class ButtonEvent extends PositionEvent {
		private final EnumMouseButton button;

		private ButtonEvent(GuiComponent component, Vec2d mousePos, EnumMouseButton button) {
			super(component, mousePos);
			this.button = button;
		}

		public EnumMouseButton getButton() {
			return button;
		}
	}

	private static abstract class DrawEvent extends PositionEvent {
		private final float partialTicks;

		private DrawEvent(GuiComponent component, Vec2d mousePos, float partialTicks) {
			super(component, mousePos);
			this.partialTicks = partialTicks;
		}

		public float getPartialTicks() {
			return partialTicks;
		}
	}

	public static final class ComponentTickEvent extends ComponentEvent {
		ComponentTickEvent(GuiComponent component) {
			super(component);
		}
	}

	public static final class PreDrawEvent extends DrawEvent {
		PreDrawEvent(GuiComponent component, Vec2d mousePos, float partialTicks) {
			super(component, mousePos, partialTicks);
		}
	}

	public static final class PostDrawEvent extends DrawEvent {
		PostDrawEvent(GuiComponent component, Vec2d mousePos, float partialTicks) {
			super(component, mousePos, partialTicks);
		}
	}

	public static final class MouseDownEvent extends ButtonEvent {
		MouseDownEvent(GuiComponent component, Vec2d mousePos, EnumMouseButton button) {
			super(component, mousePos, button);
		}
	}

	public static final class MouseUpEvent extends ButtonEvent {
		MouseUpEvent(GuiComponent component, Vec2d mousePos, EnumMouseButton button) {
			super(component, mousePos, button);
		}
	}

	public static final class MouseDragEvent extends ButtonEvent {
		MouseDragEvent(GuiComponent component, Vec2d mousePos, EnumMouseButton button) {
			super(component, mousePos, button);
		}
	}

	public static final class MouseClickEvent extends ButtonEvent {
		MouseClickEvent(GuiComponent component, Vec2d mousePos, EnumMouseButton button) {
			super(component, mousePos, button);
		}
	}

	public static final class MouseInEvent extends PositionEvent {
		MouseInEvent(GuiComponent component, Vec2d mousePos) {
			super(component, mousePos);
		}
	}

	public static final class MouseOutEvent extends PositionEvent {
		MouseOutEvent(GuiComponent component, Vec2d mousePos) {
			super(component, mousePos);
		}
	}

	public static final class MouseWheelEvent extends PositionEvent {
		private final MouseWheelDirection direction;

		MouseWheelEvent(GuiComponent component, Vec2d mousePos, MouseWheelDirection direction) {
			super(component, mousePos);
			this.direction = direction;
		}

		public MouseWheelDirection getDirection() {
			return direction;
		}
	}

	public enum MouseWheelDirection {
		UP, DOWN
	}

	public static final class PreMouseOverEvent extends ComponentEvent {
		private final Vec2d parentMousePos;

		PreMouseOverEvent(GuiComponent component, Vec2d parentMousePos) {
			super(component);
			this.parentMousePos = parentMousePos;
		}

		public Vec2d getParentMousePos() {
			return parentMousePos;
		}
	}

	public static final class KeyDownEvent extends ComponentEvent {
		private final int key;

		KeyDownEvent(GuiComponent component, int key) {
			super(component);
			this.key = key;
		}

		public int getKey() {
			return key;
		}
	}

	public static final class CharTypedEvent extends ComponentEvent {
		private final char character;

		CharTypedEvent(GuiComponent component, char character) {
			super(component);
			this.character = character;
		}

		public char getCharacter() {
			return character;
		}
	}
}

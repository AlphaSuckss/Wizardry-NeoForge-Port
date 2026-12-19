package com.teamwizardry.wizardry.lib.features.gui.components;

import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;

/** Draws nothing: a container for other components. */
public class ComponentVoid extends GuiComponent {
	public ComponentVoid(int x, int y) {
		super(x, y);
	}

	public ComponentVoid(int x, int y, int width, int height) {
		super(x, y, width, height);
	}
}

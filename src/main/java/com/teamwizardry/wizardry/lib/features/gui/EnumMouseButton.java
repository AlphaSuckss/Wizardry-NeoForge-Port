package com.teamwizardry.wizardry.lib.features.gui;

public enum EnumMouseButton {
	LEFT, RIGHT, MIDDLE, OTHER;

	public static EnumMouseButton getFromCode(int code) {
		return code >= 0 && code < 3 ? values()[code] : OTHER;
	}
}

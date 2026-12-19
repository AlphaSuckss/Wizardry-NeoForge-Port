package com.teamwizardry.wizardry.lib.features.math.interpolate;

public record StaticInterp<T>(T value) implements InterpFunction<T> {
	@Override
	public T get(float i) {
		return value;
	}
}

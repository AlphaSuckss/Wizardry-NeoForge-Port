package com.teamwizardry.wizardry.lib.features.math.interpolate;

import java.util.List;

/** Interpolates on an input between 0 and 1, inclusive. */
@FunctionalInterface
public interface InterpFunction<T> {
	InterpFunction<Float> ONE_TO_ONE = i -> i;

	T get(float i);

	default InterpFunction<T> reverse() {
		return i -> get(1 - i);
	}

	default List<T> list(int points) {
		return InterpListGenerator.getIndexList(points).stream().map(this::get).toList();
	}
}

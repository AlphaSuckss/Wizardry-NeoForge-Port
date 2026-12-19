package com.teamwizardry.wizardry.lib.features.math.interpolate;

import java.util.ArrayList;
import java.util.List;

public final class InterpListGenerator {
	private InterpListGenerator() {
	}

	public static List<Float> getIndexList(int points) {
		List<Float> list = new ArrayList<>();
		if (points <= 0) return list;
		if (points == 1) {
			list.add(0.5f);
			return list;
		}
		float step = 1f / (points - 1);
		for (float i = 0; i <= 1; i += step) list.add(i);
		return list;
	}
}

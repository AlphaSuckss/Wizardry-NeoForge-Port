package com.teamwizardry.wizardry.api.util.interp;


import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;

import java.util.List;

/**
 * Created by Demoniaque.
 */
public class InterpScale implements InterpFunction<Float> {

	private float start;
	private float finish;

	public InterpScale(float start, float finish) {

		this.start = start;
		this.finish = finish;
	}

	@Override
	public Float get(float v) {
		return Math.abs((start * (1 - v)) + (finish * v));
	}

	@Override
	public InterpFunction<Float> reverse() {
		return null;
	}

	@Override
	public List<Float> list(int i) {
		return null;
	}
}

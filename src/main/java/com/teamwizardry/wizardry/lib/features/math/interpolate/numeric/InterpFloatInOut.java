package com.teamwizardry.wizardry.lib.features.math.interpolate.numeric;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;

/** Rises from 0 to 1 over the first fraction, holds, then falls back to 0 over the last fraction. */
public class InterpFloatInOut implements InterpFunction<Float> {
	private final float fadeIn;
	private final float fadeOut;

	public InterpFloatInOut(float fadeInFraction, float fadeOutFraction) {
		this.fadeIn = fadeInFraction;
		this.fadeOut = fadeOutFraction;
	}

	public InterpFloatInOut(int fadeIn, int normal, int fadeOut) {
		this(fadeIn / (float) (fadeIn + normal + fadeOut), fadeOut / (float) (fadeIn + normal + fadeOut));
	}

	@Override
	public Float get(float i) {
		// A fraction of 0 means no fade on that side (and avoids 0 / 0 at the very start and end).
		float in = fadeIn <= 0 ? 1 : i / fadeIn;
		float out = fadeOut <= 0 ? 1 : (1 - i) / fadeOut;
		return Math.max(0f, Math.min(1f, Math.min(in, out)));
	}
}

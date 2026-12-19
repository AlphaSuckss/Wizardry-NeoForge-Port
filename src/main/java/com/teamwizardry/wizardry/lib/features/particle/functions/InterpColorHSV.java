package com.teamwizardry.wizardry.lib.features.particle.functions;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import java.awt.Color;

/** Interpolates colours by hue, saturation and brightness. */
public class InterpColorHSV implements InterpFunction<Color> {
	private final float[] a;
	private final float[] b;

	public InterpColorHSV(Color a, Color b) {
		this.a = Color.RGBtoHSB(a.getRed(), a.getGreen(), a.getBlue(), null);
		this.b = Color.RGBtoHSB(b.getRed(), b.getGreen(), b.getBlue(), null);
	}

	public InterpColorHSV(Color a, int alphaB, float hueOffsetDegrees) {
		this(a, a);
		this.b[0] += hueOffsetDegrees / 360f;
	}

	/** The colours' own alpha is ignored, as in the original: particles only fade through their alpha function. */
	@Override
	public Color get(float i) {
		return new Color(Color.HSBtoRGB(a[0] + (b[0] - a[0]) * i, a[1] + (b[1] - a[1]) * i, a[2] + (b[2] - a[2]) * i));
	}
}

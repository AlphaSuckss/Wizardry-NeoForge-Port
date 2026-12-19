package com.teamwizardry.wizardry.lib.features.animator;

@FunctionalInterface
public interface Easing {
	Easing linear = t -> t;
	Easing easeInSine = bezier(0.47, 0, 0.745, 0.715);
	Easing easeOutSine = bezier(0.39, 0.575, 0.565, 1);
	Easing easeInOutSine = bezier(0.445, 0.05, 0.55, 0.95);
	Easing easeInQuad = bezier(0.55, 0.085, 0.68, 0.53);
	Easing easeOutQuad = bezier(0.25, 0.46, 0.45, 0.94);
	Easing easeInOutQuad = bezier(0.455, 0.03, 0.515, 0.955);
	Easing easeInCubic = bezier(0.55, 0.055, 0.675, 0.19);
	Easing easeOutCubic = bezier(0.215, 0.61, 0.355, 1);
	Easing easeInOutCubic = bezier(0.645, 0.045, 0.355, 1);
	Easing easeInQuart = bezier(0.895, 0.03, 0.685, 0.22);
	Easing easeOutQuart = bezier(0.165, 0.84, 0.44, 1);
	Easing easeInOutQuart = bezier(0.77, 0, 0.175, 1);
	Easing easeInQuint = bezier(0.755, 0.05, 0.855, 0.06);
	Easing easeOutQuint = bezier(0.23, 1, 0.32, 1);
	Easing easeInOutQuint = bezier(0.86, 0, 0.07, 1);
	Easing easeInExpo = bezier(0.95, 0.05, 0.795, 0.035);
	Easing easeOutExpo = bezier(0.19, 1, 0.22, 1);
	Easing easeInOutExpo = bezier(1, 0, 0, 1);
	Easing easeInCirc = bezier(0.6, 0.04, 0.98, 0.335);
	Easing easeOutCirc = bezier(0.075, 0.82, 0.165, 1);
	Easing easeInOutCirc = bezier(0.785, 0.135, 0.15, 0.86);
	Easing easeInBack = bezier(0.6, -0.28, 0.735, 0.045);
	Easing easeOutBack = bezier(0.175, 0.885, 0.32, 1.275);
	Easing easeInOutBack = bezier(0.68, -0.55, 0.265, 1.55);

	float invoke(float progress);

	static Easing bezier(double x1d, double y1d, double x2d, double y2d) {
		float x1 = (float) x1d, y1 = (float) y1d, x2 = (float) x2d, y2 = (float) y2d;
		return progress -> {
			if (x1 == y1 && x2 == y2) return progress;
			float t = progress;
			for (int i = 0; i < 4; i++) {
				float slope = 3 * a(x1, x2) * t * t + 2 * b(x1, x2) * t + 3 * x1;
				if (slope == 0) break;
				t -= (curve(t, x1, x2) - progress) / slope;
			}
			return curve(t, y1, y2);
		};
	}

	private static float a(float p1, float p2) {
		return 1 - 3 * p2 + 3 * p1;
	}

	private static float b(float p1, float p2) {
		return 3 * p2 - 6 * p1;
	}

	private static float curve(float t, float p1, float p2) {
		return ((a(p1, p2) * t + b(p1, p2)) * t + 3 * p1) * t;
	}
}

package com.teamwizardry.wizardry.lib.features.math.interpolate.position;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

public class InterpBezier2D implements InterpFunction<Vec2d> {
	private final Vec2d start;
	private final Vec2d end;
	private final Vec2d startControl;
	private final Vec2d endControl;

	public InterpBezier2D(Vec2d start, Vec2d end) {
		this(start, end, flat(end.subtract(start)), flat(start.subtract(end)));
	}

	public InterpBezier2D(Vec2d start, Vec2d end, Vec2d startControl, Vec2d endControl) {
		this.start = start;
		this.end = end;
		this.startControl = start.add(startControl);
		this.endControl = end.add(endControl);
	}

	private static Vec2d flat(Vec2d v) {
		return new Vec2d(v.x / 2, 0);
	}

	private static double bezier(double t, double s, double e, double sc, double ec) {
		double u = 1 - t;
		return u * u * u * s + 3 * u * u * t * sc + 3 * u * t * t * ec + t * t * t * e;
	}

	@Override
	public Vec2d get(float i) {
		return new Vec2d(bezier(i, start.x, end.x, startControl.x, endControl.x),
				bezier(i, start.y, end.y, startControl.y, endControl.y));
	}
}

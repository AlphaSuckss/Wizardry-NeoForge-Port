package com.teamwizardry.wizardry.lib.features.math.interpolate.position;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import net.minecraft.world.phys.Vec3;

public class InterpBezier3D implements InterpFunction<Vec3> {
	private final Vec3 start;
	private final Vec3 end;
	private final Vec3 startControl;
	private final Vec3 endControl;

	public InterpBezier3D(Vec3 start, Vec3 end) {
		this(start, end, flat(end.subtract(start)), flat(start.subtract(end)));
	}

	public InterpBezier3D(Vec3 start, Vec3 end, Vec3 startControl, Vec3 endControl) {
		this.start = start;
		this.end = end;
		this.startControl = start.add(startControl);
		this.endControl = end.add(endControl);
	}

	private static Vec3 flat(Vec3 v) {
		return new Vec3(v.x / 2, 0, v.z / 2);
	}

	private static double bezier(double t, double s, double e, double sc, double ec) {
		double u = 1 - t;
		return u * u * u * s + 3 * u * u * t * sc + 3 * u * t * t * ec + t * t * t * e;
	}

	@Override
	public Vec3 get(float i) {
		return new Vec3(bezier(i, start.x, end.x, startControl.x, endControl.x),
				bezier(i, start.y, end.y, startControl.y, endControl.y),
				bezier(i, start.z, end.z, startControl.z, endControl.z));
	}
}

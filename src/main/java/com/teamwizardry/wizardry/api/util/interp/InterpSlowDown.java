package com.teamwizardry.wizardry.api.util.interp;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import com.teamwizardry.wizardry.api.util.CubicBezier;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Created by Demoniaque.
 */
public class InterpSlowDown implements InterpFunction<Vec3> {

	private static final CubicBezier CURVE = new CubicBezier(0.22f, 0.86f, 0.3f, 0.96f);

	private final Vec3 start;
	private final Vec3 finish;

	public InterpSlowDown(Vec3 start, Vec3 finish) {
		this.start = start;
		this.finish = finish;
	}

	@Override
	public Vec3 get(float v) {
		double x = CURVE.eval(v);
		return start.subtract(finish).scale(x);
	}

	@Override
	public InterpFunction<Vec3> reverse() {
		return null;
	}

	@Override
	public List<Vec3> list(int i) {
		return null;
	}
}

package com.teamwizardry.wizardry.lib.features.math.interpolate.position;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class InterpHelix implements InterpFunction<Vec3> {
	private final Vec3 start;
	private final Vec3 axis;
	private final Vec3 perpX;
	private final Vec3 perpY;
	private final float radius1;
	private final float radius2;
	private final float radians;
	private final float offset;

	public InterpHelix(Vec3 point1, Vec3 point2, float radius1, float radius2, float rotations, float offset) {
		this.start = point1;
		this.axis = point2.subtract(point1);
		Vec3 normal = axis.normalize();
		Vec3 cross = normal.cross(new Vec3(0, 1, 0));
		this.perpX = cross.lengthSqr() < 1.0E-8 ? new Vec3(1, 0, 0) : cross.normalize();
		this.perpY = normal.cross(perpX);
		this.radius1 = radius1;
		this.radius2 = radius2;
		this.radians = (float) (rotations * 2 * Math.PI);
		this.offset = (float) (offset * 2 * Math.PI);
	}

	@Override
	public Vec3 get(float i) {
		double radius = radius1 + (radius2 - radius1) * (double) i;
		float t = i * radians + offset;
		return start.add(axis.scale(i)).add(perpX.scale(radius * Mth.cos(t))).add(perpY.scale(radius * Mth.sin(t)));
	}
}

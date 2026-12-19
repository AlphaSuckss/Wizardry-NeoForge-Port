package com.teamwizardry.wizardry.lib.features.math.interpolate.position;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class InterpCircle implements InterpFunction<Vec3> {
	private final Vec3 origin;
	private final Vec3 perpX;
	private final Vec3 perpY;
	private final float radius;
	private final float rotations;
	private final float offset;

	public InterpCircle(Vec3 origin, Vec3 normal, float radius) {
		this(origin, normal, radius, 1, 0);
	}

	public InterpCircle(Vec3 origin, Vec3 normal, float radius, float rotations) {
		this(origin, normal, radius, rotations, 0);
	}

	public InterpCircle(Vec3 origin, Vec3 normalVector, float radius, float rotations, float offset) {
		Vec3 normal = normalVector.normalize();
		Vec3 cross = normal.cross(new Vec3(0, 1, 0));
		this.perpX = cross.lengthSqr() == 0 ? new Vec3(1, 0, 0) : cross;
		this.perpY = normal.cross(perpX);
		this.origin = origin;
		this.radius = radius;
		this.rotations = rotations;
		this.offset = offset;
	}

	@Override
	public Vec3 get(float i) {
		float t = (float) ((i * rotations + offset) * 2 * Math.PI);
		return origin.add(perpX.scale(radius * Mth.cos(t))).add(perpY.scale(radius * Mth.sin(t)));
	}
}

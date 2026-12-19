package com.teamwizardry.wizardry.lib.features.math.interpolate.position;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import net.minecraft.world.phys.Vec3;

public record InterpLine(Vec3 start, Vec3 end) implements InterpFunction<Vec3> {
	@Override
	public Vec3 get(float i) {
		return start.add(end.subtract(start).scale(i));
	}
}

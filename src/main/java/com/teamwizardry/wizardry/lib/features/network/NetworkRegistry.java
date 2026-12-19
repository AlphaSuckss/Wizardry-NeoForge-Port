package com.teamwizardry.wizardry.lib.features.network;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class NetworkRegistry {
	private NetworkRegistry() {
	}

	public record TargetPoint(Level level, double x, double y, double z, double range) {
		public TargetPoint(Level level, Vec3 pos, double range) {
			this(level, pos.x, pos.y, pos.z, range);
		}

		public TargetPoint(Level level, BlockPos pos, double range) {
			this(level, pos.getX(), pos.getY(), pos.getZ(), range);
		}
	}
}

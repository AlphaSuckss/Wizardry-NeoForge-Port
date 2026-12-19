package com.teamwizardry.wizardry.api.util;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public final class TeleportUtil {
	private TeleportUtil() {
	}

	public static void teleportToDimension(Entity entity, ResourceKey<Level> dimension, double x, double y, double z) {
		if (!(entity.level() instanceof ServerLevel level)) return;
		ServerLevel target = level.getServer().getLevel(dimension);
		if (target != null) entity.changeDimension(new DimensionTransition(target, new Vec3(x, y, z), Vec3.ZERO, entity.getYRot(), entity.getXRot(), DimensionTransition.DO_NOTHING));
	}
}

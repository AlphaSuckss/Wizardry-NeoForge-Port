package com.teamwizardry.wizardry.common.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.Level;

public class WizardryFlyablePathNavigator extends FlyingPathNavigation {
	public WizardryFlyablePathNavigator(Mob mob, Level level) {
		super(mob, level);
		setCanFloat(true);
		setCanPassDoors(true);
	}

	@Override
	public boolean isStableDestination(BlockPos pos) {
		return true;
	}
}

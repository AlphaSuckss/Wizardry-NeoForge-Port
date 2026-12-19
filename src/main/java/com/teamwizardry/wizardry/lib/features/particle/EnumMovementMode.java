package com.teamwizardry.wizardry.lib.features.particle;

public enum EnumMovementMode {
	/** Always head for the point given by the position function. */
	TOWARD_POINT,
	/** Move the way the position function moves, so collisions leave a lasting offset. */
	IN_DIRECTION
}

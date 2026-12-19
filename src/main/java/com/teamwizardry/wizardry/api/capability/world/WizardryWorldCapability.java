package com.teamwizardry.wizardry.api.capability.world;

import com.teamwizardry.wizardry.init.ModCapabilities;
import net.minecraft.world.level.Level;

public final class WizardryWorldCapability {
	private WizardryWorldCapability() {
	}

	public static WizardryWorld get(Level world) {
		return world.getData(ModCapabilities.WORLD);
	}
}

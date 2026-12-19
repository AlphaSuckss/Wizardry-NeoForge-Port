package com.teamwizardry.wizardry.api.capability.player.miscdata;

import com.teamwizardry.wizardry.init.ModCapabilities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

public final class MiscCapabilityProvider {
	private MiscCapabilityProvider() {
	}

	@Nullable
	public static IMiscCapability getCap(Entity entity) {
		return entity instanceof Player ? entity.getData(ModCapabilities.MISC) : null;
	}
}

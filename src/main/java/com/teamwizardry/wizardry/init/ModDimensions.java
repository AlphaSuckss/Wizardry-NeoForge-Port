package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class ModDimensions {
	public static final ResourceKey<Level> UNDERWORLD = ResourceKey.create(Registries.DIMENSION, Wizardry.location("underworld"));

	private ModDimensions() {
	}
}

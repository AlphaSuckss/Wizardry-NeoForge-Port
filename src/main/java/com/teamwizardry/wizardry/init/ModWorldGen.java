package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.world.ManaLakeFeature;
import com.teamwizardry.wizardry.common.world.underworld.UnderworldChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class ModWorldGen {
	private ModWorldGen() {
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.FEATURE, Wizardry.location("mana_lake"), ManaLakeFeature::new);
		event.register(Registries.CHUNK_GENERATOR, Wizardry.location("underworld"), () -> UnderworldChunkGenerator.CODEC);
	}
}

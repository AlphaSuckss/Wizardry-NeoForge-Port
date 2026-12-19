package com.teamwizardry.wizardry.lib.features.utilities.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/** Runs code only on a game client. Use an anonymous class with {@code @OnlyIn(Dist.CLIENT)} on the method. */
@FunctionalInterface
public interface ClientRunnable {
	static void run(ClientRunnable runnable) {
		if (FMLEnvironment.dist == Dist.CLIENT) runnable.runIfClient();
	}

	void runIfClient();
}

package com.teamwizardry.wizardry.lib.features.particle.functions;

import com.teamwizardry.wizardry.lib.features.particle.ParticleBase;

@FunctionalInterface
public interface TickFunction {
	void tick(ParticleBase particle);
}

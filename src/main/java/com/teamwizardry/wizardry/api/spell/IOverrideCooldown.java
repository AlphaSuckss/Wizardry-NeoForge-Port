package com.teamwizardry.wizardry.api.spell;

import net.minecraft.world.level.Level;


/**
 * Created by Demoniaque.
 */
public interface IOverrideCooldown {

	int getNewCooldown(Level world, SpellData spell, SpellRing ring);
}

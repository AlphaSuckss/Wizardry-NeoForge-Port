package com.teamwizardry.wizardry.api.spell;

import net.minecraft.world.level.Level;


/**
 * Created by Demoniaque.
 */
public interface ILingeringModule {

	int getLingeringTime(Level world, SpellData spell, SpellRing spellRing);

	/**
	 * Runs once when lingering starts
	 */
	default boolean runOnStart(Level world, SpellData spell, SpellRing spellRing) {
		return true;
	}

	/**
	 * Runs once when lingering ends
	 */
	default boolean runOnFinish(Level world, SpellData spell, SpellRing spellRing) {
		return true;
	}
}

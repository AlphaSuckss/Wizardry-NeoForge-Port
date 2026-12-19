package com.teamwizardry.wizardry.api.events;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;

/**
 * Created by Demoniaque.
 */
public class SpellCastEvent extends Event implements net.neoforged.bus.api.ICancellableEvent {

	private final Level world;
	private SpellRing spellRing;
	private SpellData spellData;

	public SpellCastEvent(Level world, SpellRing spellRing, SpellData spellData) {
		this.world = world;
		this.spellRing = spellRing;
		this.spellData = spellData;
	}


	public SpellRing getSpellRing() {
		return spellRing;
	}

	public void setSpellRing(SpellRing spellRing) {
		this.spellRing = spellRing;
	}

	public SpellData getSpellData() {
		return spellData;
	}

	public void setSpellData(SpellData spellData) {
		this.spellData = spellData;
	}

	public Level getWorld() {
		return world;
	}
}

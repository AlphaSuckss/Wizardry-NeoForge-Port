package com.teamwizardry.wizardry.api.spell;

import com.teamwizardry.wizardry.api.SpellObjectManager;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorld;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorldCapability;
import net.minecraft.world.level.Level;


/**
 * Created by Demoniaque.
 */
public interface IDelayedModule {

	void runDelayedEffect(Level world, SpellData spell, SpellRing spellRing);

	default void addDelayedSpell(Level world, SpellRing spellRing, SpellData data, int expiry) {
		WizardryWorld worldCap = WizardryWorldCapability.get(world);
		worldCap.getSpellObjectManager().addDelayed(new SpellObjectManager.DelayedObject(world, data, spellRing), expiry);
	}
}

package com.teamwizardry.wizardry.common.item.dusts;

import com.teamwizardry.wizardry.common.advancement.IPickupAchievement;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.neoforged.neoforge.common.property.Properties;

public class ItemDevilDust extends ItemMod implements IPickupAchievement {
	public ItemDevilDust() {
		super("devil_dust", new Properties().fireResistant());
	}

	@Override
	public String getAdvancementOnPickup() {
		return "advancement_devildust";
	}
}

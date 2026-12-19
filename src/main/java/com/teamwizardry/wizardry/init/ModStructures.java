package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.structure.StructureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;

public final class ModStructures {

	public static final ResourceLocation CRAFTING_PLATE = Wizardry.location("crafting_plate");
	public static final ResourceLocation MANA_BATTERY = Wizardry.location("mana_battery");
	public static StructureManager structureManager;

	private ModStructures() {
	}

	public static void init() {
		structureManager = new StructureManager();
		structureManager.addStructure(CRAFTING_PLATE, new BlockPos(4, 1, 4));
		structureManager.addStructure(MANA_BATTERY, new BlockPos(4, 4, 4));
	}
}


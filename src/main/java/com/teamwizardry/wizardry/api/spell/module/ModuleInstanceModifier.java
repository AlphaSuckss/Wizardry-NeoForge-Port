package com.teamwizardry.wizardry.api.spell.module;

import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRange;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.util.DefaultHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;

import java.awt.*;

public class ModuleInstanceModifier extends ModuleInstance {

	public ModuleInstanceModifier(IModuleModifier moduleClass, ModuleFactory createdByFactory, String subModuleID, ResourceLocation icon, ItemStack itemStack, Color primaryColor, Color secondaryColor,
			DefaultHashMap<Attribute, AttributeRange> attributeRanges) {
		super(moduleClass, createdByFactory, subModuleID, icon, itemStack, primaryColor, secondaryColor, attributeRanges);
	}

	@Override
	public ModuleType getModuleType() {
		return ModuleType.MODIFIER;
	}

	public String getShortHandName() {
		return LibrarianLib.PROXY.translate(getShortHandKey());
	}

	public String getShortHandKey() {
		return "wizardry.spell." + moduleNBTKey + ".short";
	}

}

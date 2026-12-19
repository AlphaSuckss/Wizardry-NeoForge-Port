package com.teamwizardry.wizardry.api.spell.module;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRange;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.util.DefaultHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

public class ModuleInstanceShape extends ModuleInstance {

	public ModuleInstanceShape(IModuleShape moduleClass, ModuleFactory createdByFactory, ItemStack itemStack, String subModuleID, ResourceLocation icon, Color primaryColor, Color secondaryColor,
			DefaultHashMap<Attribute, AttributeRange> attributeRanges) {
		super(moduleClass, createdByFactory, subModuleID, icon, itemStack, primaryColor, secondaryColor, attributeRanges);
	}

	@Override
	public ModuleType getModuleType() {
		return ModuleType.SHAPE;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean ignoreResultsForRendering() {
		return ((IModuleShape)moduleClass).ignoreResultsForRendering();
	}

	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean shouldRunChildren() {
		return ((IModuleShape)moduleClass).shouldRunChildren();
	}
	
	/**
	 * Only return false if the spellData cannot be taxed from mana. Return true otherwise.
	 */
	@Override
	public boolean run(Level world, SpellData spell, SpellRing spellRing) {
		return ((IModuleShape) moduleClass).run(world, this, spell, spellRing);
	}

	/**
	 * Will render whatever GL code is specified here while the spell is being held by the
	 * player's hand.
	 */
	@Override
	@OnlyIn(Dist.CLIENT)
	public SpellData renderVisualization(Level world, SpellData data, SpellRing ring, float partialTicks) {
		return ((IModuleShape) moduleClass).renderVisualization(world, this, data, ring, partialTicks);
	}
	
	/**
	 * This method runs client side when the spellData runs. Spawn particles here.
	 */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, SpellData spell, SpellRing spellRing) {
		((IModuleShape) moduleClass).renderSpell(world, this, spell, spellRing);
	}
}

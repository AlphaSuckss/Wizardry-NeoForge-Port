package com.teamwizardry.wizardry.api.spell;

import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.ModifierPredicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

public class SpellModifierRegistry
{
	private static WeakHashMap<UUID, HashMap<ResourceLocation, ModifierPredicate>> entityModifiers = new WeakHashMap<>();

	public static boolean addModifier(Entity entity, ResourceLocation loc, ModifierPredicate predicate) {
		HashMap<ResourceLocation, ModifierPredicate> predicates = entityModifiers.get(entity.getUUID());
		if (predicates == null) predicates = new HashMap<>();
		
		predicates.put(loc, predicate);
		entityModifiers.put(entity.getUUID(), predicates);
		
		return false;
	}
	
	public static boolean removeModifier(Entity entity, ResourceLocation loc)
	{
		HashMap<ResourceLocation, ModifierPredicate> predicates = entityModifiers.get(entity.getUUID());
		if (predicates == null) return false;
		return predicates.remove(loc) != null;
	}
	
	public static List<AttributeModifier> compileModifiers(Entity entity, SpellRing spell, SpellData data)
	{
		List<AttributeModifier> modifiers = new LinkedList<>();
		BaublesSupport.addModifiers(entity, modifiers);
		HashMap<ResourceLocation, ModifierPredicate> predicates = entityModifiers.get(entity.getUUID());
		if (predicates == null)
			return modifiers;

		for (ModifierPredicate predicate : predicates.values())
			modifiers.addAll(predicate.apply(spell, data));
		return modifiers;
	}
}

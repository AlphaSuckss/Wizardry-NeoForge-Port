package com.teamwizardry.wizardry.api.spell;

import java.util.Map;
import net.minecraft.world.item.component.CustomData;
import com.google.common.collect.MapMaker;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceModifier;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class SpellUtils {

	// TODO: config this
	public final static Item CODE_LINE_BREAK = ModItems.DEVIL_DUST;

	public static void copySpell(ItemStack from, ItemStack to) {
		ListTag spell = getSpell(from);
		if (spell == null) return;

		if (to.getItem() instanceof INacreProduct && from.getItem() instanceof INacreProduct) {
			NBTHelper.setFloat(to, NBTConstants.NBT.RAND, NBTHelper.getFloat(from, NBTConstants.NBT.RAND, -1));
		}
		
		if (from.has(DataComponents.CUSTOM_NAME)) to.set(DataComponents.CUSTOM_NAME, from.get(DataComponents.CUSTOM_NAME));

		infuseSpell(to, spell);
	}

	public static void transferSpell(ItemStack from, ItemStack to) {
		ListTag spell = uninfuseSpell(from);
		if (spell == null) return;

		if (to.getItem() instanceof INacreProduct.INacreDecayProduct && from.getItem() instanceof INacreProduct.INacreDecayProduct) {
			NBTHelper.setFloat(to, NBTConstants.NBT.RAND, NBTHelper.getFloat(from, NBTConstants.NBT.RAND, -1));
		}

		infuseSpell(to, spell);
	}

	@Nullable
	public static ListTag getSpell(ItemStack spellHolder) {
		if (NBTHelper.hasNBTEntry(spellHolder, NBTConstants.NBT.SPELL)) {
			return NBTHelper.getList(spellHolder, NBTConstants.NBT.SPELL, Tag.TAG_COMPOUND);
		}

		return null;
	}

	public static void infuseSpell(ItemStack toInfuse, ListTag spell) {
		NBTHelper.setBoolean(toInfuse, "infused", true);
		NBTHelper.setList(toInfuse, NBTConstants.NBT.SPELL, spell);
	}

	@Nullable
	public static ListTag uninfuseSpell(ItemStack toUninfuse) {
		if (NBTHelper.hasNBTEntry(toUninfuse, "infused"))
			NBTHelper.removeNBTEntry(toUninfuse, "infused");

		if (NBTHelper.hasNBTEntry(toUninfuse, NBTConstants.NBT.SPELL)) {
			ListTag spell = NBTHelper.getList(toUninfuse, NBTConstants.NBT.SPELL, Tag.TAG_COMPOUND);
			NBTHelper.removeNBTEntry(toUninfuse, NBTConstants.NBT.SPELL);

			return spell;
		}

		return null;
	}

	public static Color getAverageSpellColor(List<SpellRing> spellChains) {
		List<Color> colorSet = new ArrayList<>();

		ListTag list = new ListTag();
		for (SpellRing spellRing : spellChains) {
			colorSet.add(spellRing.getPrimaryColor());
			//colorSet.add(spellRing.getSecondaryColor());
			list.add(spellRing.serializeNBT());
		}

		if (colorSet.size() == 1) return colorSet.get(0);

		Color lastColor = ColorUtils.mixColors(colorSet);

		boolean r = lastColor.getRed() == 0;
		boolean g = lastColor.getGreen() == 0;
		boolean b = lastColor.getBlue() == 0;

		if (g ? !(b && r) : b) return lastColor;
		if (lastColor.getRed() / lastColor.getBlue() < 0.8 || lastColor.getRed() / lastColor.getGreen() < 0.8) {
			// todo: rebalance the color so its not white-ish
		}

		return lastColor;
	}

	public static void runSpell(Level world, ItemStack spellHolder, SpellData data) {
		if (world.isClientSide) return;

		Entity caster = data.getCaster(world);
		if (caster instanceof LivingEntity && !BaublesSupport.hasHalo((LivingEntity) caster))
			return;

		for (SpellRing spellRing : getSpellChains(spellHolder)) {
			spellRing.runSpellRing(world, data, false);
		}
	}

	public static void runSpell(Level world, List<SpellRing> chains, SpellData data) {
		if (world.isClientSide) return;

		Entity caster = data.getCaster(world);
		if ((data.getData(SpellData.DefaultKeys.CAPABILITY) == null) || (caster instanceof Player && !BaublesSupport.hasHalo((LivingEntity) caster)))
			return;

		for (SpellRing spellRing : chains) {
			spellRing.runSpellRing(world, data, false);
		}
	}

	/**
	 * Gets all SpellRings that exist in an ItemStack with the children of each ring inside
	 * of them, compressed essentially.
	 * This basically returns the head of each spellData chain only.
	 *
	 * @param spellHolder The ItemStack containing the spells.
	 * @return List with all spellData ring heads in the stack.
	 */
	public static List<SpellRing> getSpellChains(ItemStack spellHolder) {
		CustomData data = spellHolder.get(DataComponents.CUSTOM_DATA);
		if (data == null) return List.of();
		return CHAINS.computeIfAbsent(data, key -> {
			ListTag list = NBTHelper.getList(spellHolder, NBTConstants.NBT.SPELL, Tag.TAG_COMPOUND);
			return list == null ? List.of() : List.copyOf(getSpellChains(list));
		});
	}

	/** The spells of the items in use. The data of an item is never changed, only replaced. The keys are compared by identity. */
	private static final Map<CustomData, List<SpellRing>> CHAINS = new MapMaker().weakKeys().makeMap();

	/**
	 * Gets all spellData ring heads (containing children inside of each).
	 *
	 * @param list ListTag where each tag contains a whole SpellRing chain.
	 * @return List with the spellData ring heads.
	 */
	public static List<SpellRing> getSpellChains(ListTag list) {
		ArrayList<SpellRing> rings = new ArrayList<>();
		for (int i = 0; i < list.size(); i++) {
			CompoundTag compound = list.getCompound(i);
			SpellRing ring = SpellRing.deserializeRing(compound);
			if (ring == null) continue;
			rings.add(ring);
		}
		return rings;
	}

	public static List<List<ModuleInstance>> deserializeModuleList(ListTag list) {
		List<List<ModuleInstance>> modules = new ArrayList<>();
		List<ModuleInstance> moduleList = new ArrayList<>();
		for (int i = 0; i < list.size(); i++) {
			Tag base = list.get(i);
			if (!(base instanceof StringTag)) continue;
			StringTag string = (StringTag) base;
			if (string.getAsString().isEmpty()) {
				if (!moduleList.isEmpty())
					modules.add(moduleList);
				moduleList = new ArrayList<>();
			}
			ModuleInstance module = ModuleInstance.deserialize(string);
			if (module == null) continue;
			moduleList.add(module);
		}
		if (!moduleList.isEmpty())
			modules.add(moduleList);
		return modules;
	}

	/**
	 * Gets a list of items required to create the given list of spell module chains.
	 *
	 * @param modules The list of spell module chains.
	 * @return A list of required items.
	 */
	public static List<ItemStack> getSpellItems(List<List<ModuleInstance>> modules) {
		Deque<ItemStack> items = new ArrayDeque<>();
		for (List<ModuleInstance> moduleList : modules) {
			for (ModuleInstance module : moduleList) {
				ItemStack stack = module.getItemStack();
				ItemStack last = items.peekLast();
				if (last == null)
					items.add(stack.copy());
				else if (ItemMod.getVariant(last) == ItemMod.getVariant(stack) && last.is(stack.getItem()))
					last.grow(stack.getCount());
				else
					items.add(stack.copy());
			}
			items.add(new ItemStack(CODE_LINE_BREAK));
		}
		items.add(new ItemStack(ModItems.PEARL_NACRE));
		return new ArrayList<>(items);
	}

	/**
	 * Gives a list of all non-modifier modules in a spell.
	 *
	 * @param modules The list of spell chains in the spell.
	 * @return The list of spell chains containing only essential modules.
	 */
	public static List<List<ModuleInstance>> getEssentialModules(List<List<ModuleInstance>> modules) {
		List<List<ModuleInstance>> essentialModules = new ArrayList<>();
		modules.forEach(moduleList -> {
			List<ModuleInstance> essentialList = new ArrayList<>();
			moduleList.forEach(module -> {
				if (!(module instanceof ModuleInstanceModifier))
					essentialList.add(module);
			});
			essentialModules.add(essentialList);
		});
		return essentialModules;
	}

	/**
	 * Gets all SpellRings children from the passed spellRing object with itself included.
	 *
	 * @param spellRing The SpellRing to uncompress.
	 * @return List with all spellData rings that exist in the spellRing including itself.
	 */
	public static List<SpellRing> getAllSpellRings(SpellRing spellRing) {
		List<SpellRing> rings = new ArrayList<>();
		SpellRing tempSpellRing = spellRing;
		while (tempSpellRing != null) {
			rings.add(tempSpellRing);
			tempSpellRing = tempSpellRing.getChildRing();
		}
		return rings;
	}

	/**
	 * Gets all SpellRings that exist in an ItemStack with children of each ring included
	 * in the list returned.
	 *
	 * @param spellHolder The ItemStack containing the spellData.
	 * @return List with all spellData rings that exist in the stack.
	 */
	public static List<SpellRing> getAllSpellRings(ItemStack spellHolder) {
		List<SpellRing> rings = new ArrayList<>();
		List<SpellRing> heads = getSpellChains(spellHolder);
		for (SpellRing spellRing : heads) {
			SpellRing tempSpellRing = spellRing;
			while (tempSpellRing != null) {
				rings.add(tempSpellRing);
				tempSpellRing = tempSpellRing.getChildRing();
			}
		}
		return rings;
	}
}

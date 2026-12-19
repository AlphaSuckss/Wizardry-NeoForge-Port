package com.teamwizardry.wizardry.api.spell;

import com.google.common.collect.ArrayListMultimap;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRange;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceModifier;
import com.teamwizardry.wizardry.api.spell.module.ModuleOverrideHandler;
import com.teamwizardry.wizardry.api.util.FixedPointUtils;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Modules ala IBlockStates. <br />
 * <b>IMPORTANT</b>: All new NBT fields, which are float or double should be stored in their fixed point form.
 * Also lists and compounds must be sorted by some arbitrary, but fixed, order.
 * This way it is assured that the {@link Tag#equals} in the resulting NBT is reliable.
 */
public class SpellRing implements NBTSerializable<CompoundTag> {

	/**
	 * Mostly used as a cache key. <br/>
	 * <b>NOTE</b>: Must be initialized only by {@link #serializeNBT()} to have a normalized key!
	 */
	private CompoundTag serializedTag = null;

	/**
	 * Store all processed modifier info and any extra you want here.
	 * Used by modifier processing and the WorktableGUI to save GUI in TileWorktable <br/>
	 * <b>NOTE</b>: Must be initialized only by {@link #processModifiers()} or {@link #deserializeNBT(CompoundTag)}
	 * to have normalized keys, used for cache nbt!
	 */
	private CompoundTag informationTag = new CompoundTag();

	/**
	 * A map holding compile time modifiers.
	 */
	private ArrayListMultimap<Operation, AttributeModifierSpellRing> compileTimeModifiers = ArrayListMultimap.create();

	/**
	 * Primary rendering color.
	 */
	private Color primaryColor = Color.WHITE;

	/**
	 * Secondary rendering color.
	 */
	private Color secondaryColor = Color.WHITE;

	/**
	 * The Module of this Ring.
	 */
	@Nullable
	private ModuleInstance module;

	/**
	 * The parent ring of this Ring, the ring that will have been run before this.
	 */
	@Nullable
	private SpellRing parentRing = null;

	/**
	 * The child ring of this Ring, the ring that will run after this.
	 */
	@Nullable
	private SpellRing childRing = null;

	/**
	 * A module override handler.
	 */
	private ModuleOverrideHandler lazy_overrideHandler = null;    // "lazy" means, that access to variable should be done only over getter

	/**
	 * Differentiate between spellrings easily.
	 */
	@Nullable
	private UUID uniqueID;

	/**
	 * The constructor.<br/>
	 * <b>NOTE</b>: Called only for deserialization.
	 */
	private SpellRing() {
	}

	/**
	 * The constructor. <br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 *
	 * @param module the module to construct the spell from.
	 */
	SpellRing(ModuleInstance module) {
		setModule(module);
	}

	/**
	 * Deserializes a spell ring from given NBT. <br/>
	 * Please don't misuse this.
	 *
	 * @param compound the tag compound to deserialize from
	 * @return A created spell ring.
	 */
	public static SpellRing deserializeRing(CompoundTag compound) {
		SpellRing ring = new SpellRing();
		ring.deserializeNBT(compound);

		SpellRing lastRing = ring;
		while (lastRing != null) {
			if (lastRing.getChildRing() == null) break;

			lastRing = lastRing.getChildRing();
		}
		if (lastRing != null) lastRing.updateColorChain();

		return ring;
	}

	/**
	 * Returns a normalized NBT tag compound for information from a source.
	 *
	 * @param informationMap a source key-value list, storing information.
	 * @return normalized information NBT compound
	 */
	private static CompoundTag sortInformationTag(Map<String, Float> informationMap) {
		ArrayList<Pair<String, Float>> sortedInformationList = new ArrayList<>(informationMap.size());
		informationMap.forEach((key, val) -> sortedInformationList.add(Pair.of(key, FixedPointUtils.doubleToFixed(val))));
		sortedInformationList.sort(Comparator.comparing(Pair::getKey));

		CompoundTag newInformationTag = new CompoundTag();
		for (Pair<String, Float> entry : sortedInformationList) {
			FixedPointUtils.setFixedToNBT(newInformationTag, entry.getKey(), entry.getValue());
		}

		return newInformationTag;
	}

	/**
	 * Returns a normalized NBT tag compound for information from a source.
	 *
	 * @param informationNbt a source NBT compound
	 * @return normalized information NBT compound
	 */
	private static CompoundTag sortInformationTag(CompoundTag informationNbt) {
		ArrayList<Pair<String, Float>> sortedInformationList = new ArrayList<>(informationNbt.size());
		for (String key : informationNbt.getAllKeys()) {
			sortedInformationList.add(Pair.of(key, FixedPointUtils.getFixedFromNBT(informationNbt, key)));
		}
		sortedInformationList.sort(Comparator.comparing(Pair::getKey));

		CompoundTag newInformationTag = new CompoundTag();
		for (Pair<String, Float> entry : sortedInformationList) {
			FixedPointUtils.setFixedToNBT(newInformationTag, entry.getKey(), entry.getValue());
		}

		return newInformationTag;
	}

	/**
	 * Returns a normalized modifier tag list.
	 *
	 * @param modifierList the modifier list.
	 * @return the normalized tag list.
	 */
	private static ListTag sortModifierList(List<CompoundTag> modifierList) {
		ListTag attribs = new ListTag();

		modifierList.sort(SpellRing::compareModifierCompounds);
		for (CompoundTag modifierCompound : modifierList) {
			attribs.add(modifierCompound);
		}

		return attribs;
	}

	private static int compareModifierCompounds(CompoundTag nbt1, CompoundTag nbt2) {
		int op1 = nbt1.getInt("operation");
		int op2 = nbt2.getInt("operation");

		if (op1 != op2)
			return (op1 - op2) > 0 ? 1 : -1;

		return nbt1.getString("attribute").compareTo(nbt2.getString("attribute"));
	}

	/**
	 * Will run the spellData from this ring and down to it's children including rendering.
	 *
	 * @param data                 The SpellData object.
	 * @param makeSpellIndependant Whether to leave the given data as it is, and work on a copy.
	 */
	public void runSpellRing(Level world, SpellData data, boolean makeSpellIndependant) {
		run(world, makeSpellIndependant ? data.copy() : data, false);
	}

	/** Runs a lingering spell for another tick. Nothing in the chain starts to linger again. */
	public void continueSpellRing(Level world, SpellData data) {
		run(world, data, true);
	}

	private void run(Level world, SpellData data, boolean lingers) {
		if (module == null) return;
		Entity caster = data.getCaster(world);
		if (caster != null) data.processCastTimeModifiers(caster, this);
		if (module.castSpell(world, data, this, lingers) && module.shouldRunChildren() && childRing != null) childRing.run(world, data, lingers);
	}

	/**
	 * Get a modifier in this ring between the range. Returns the true attribute value, unmodified by any other attributeModifiers.
	 *
	 * @param attribute The attribute you want. List in {@link AttributeRegistry} for default attributeModifiers.
	 * @return The {@code double} potency of a modifier.
	 */
	public final double getTrueAttributeValue(Attribute attribute) {
		if (module == null) return 0;

		double current = FixedPointUtils.getDoubleFromNBT(informationTag, attribute.getNbtName());

		AttributeRange range = module.getAttributeRanges().get(attribute);

		return Mth.clamp(current, range.min, range.max);
	}

	//TODO: orb holders
	public boolean taxCaster(Level world, SpellData data, double multiplier, boolean failSound) {
		if(data.getData(SpellData.DefaultKeys.CASTER) == null) return true;

		// Nobody is left to pay when the caster has logged out or died.
		Entity caster = data.getCaster(world);
		if (caster == null) return false;

		IManaCapability cap = ManaCapabilityProvider.getCap(caster);
		if (cap == null) return false;

		double manaDrain = getManaDrain(data) * multiplier;
		double burnoutFill = getBurnoutFill(data) * multiplier;

		boolean fail = false;

		try (ManaManager.CapManagerBuilder mgr = ManaManager.forObject(caster)) {
			if (mgr.getMana() < manaDrain) fail = true;

			mgr.removeMana(manaDrain);
			mgr.addBurnout(burnoutFill);
		}

		if (fail && failSound) {

			Vec3 origin = data.getOriginWithFallback(world);
			if (origin != null)
				world.playSound(null, BlockPos.containing(origin), ModSounds.SPELL_FAIL, SoundSource.NEUTRAL, 1f, 1f);
		}

		return !fail;
	}

	public boolean taxCaster(Level world, SpellData data, boolean failSound) {
		return taxCaster(world, data, 1, failSound);
	}

	public boolean isContinuous() {
		if (module != null) {
			return module.getModuleClass() instanceof IContinuousModule;
		}
		return false;
	}

//	public final float getCapeReduction(LivingEntity caster) {
//		ItemStack stack = BaublesSupport.getItem(caster, ModItems.CAPE);
//		if (stack != ItemStack.EMPTY) {
//			float time = NBTHelper.getInt(stack, "maxTick", 0);
//			return (float) Mth.clamp(1 - (time / 1000000.0), 0.25, 1);
//		}
//		return 1;
//	}

	/**
	 * Get all the children rings of this ring excluding itself.
	 */
	public final Set<SpellRing> getAllChildRings() {
		Set<SpellRing> childRings = new HashSet<>();

		if (childRing == null) return childRings;

		SpellRing tempModule = childRing;
		while (tempModule != null) {
			childRings.add(tempModule);
			tempModule = tempModule.getChildRing();
		}
		return childRings;
	}

	/**
	 * Get a modifier in this ring between the range. Returns the attribute value, modified by burnout and multipliers, for use in a spell.
	 *
	 * @param world
	 * @param attribute The attribute you want. List in {@link AttributeRegistry} for default attributeModifiers.
	 * @param data      The data of the spell being cast, used to get caster-specific modifiers.
	 * @return The {@code double} potency of a modifier.
	 */
	public final float getAttributeValue(Level world, Attribute attribute, SpellData data) {
		if (module == null) return 0;

		float current = FixedPointUtils.getDoubleFromNBT(informationTag, attribute.getNbtName());

		AttributeRange range = module.getAttributeRanges().get(attribute);

		current = Mth.clamp(current, range.min, range.max);
		current = data.getCastTimeValue(attribute, current);
		current *= getPlayerBurnoutMultiplier(world, data);
		current *= getPowerMultiplier();

		return current;
	}

	@Nullable
	public SpellRing getChildRing() {
		return childRing;
	}

	/**
	 * Will process all modifiers and attributeModifiers set.
	 * WILL RESET THE INFORMATION TAG. <br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 */
	void processModifiers() {
		HashMap<String, Float> informationMap = new HashMap<>();

		if (module != null) {
			// So first of all we take all the ranges possible for the modifiers of this module
			// We then add them all to the informationMap in their minimum values to buff them later below.
			module.getAttributeRanges().forEach((attribute, range) -> {
				informationMap.put(attribute.getNbtName(), range.min);
			});
		}

		// Look through every operation we can do
		// If the compileTimeModifiers map has modifiers for the operation, lets do them.
		for (Operation op : Operation.values()) {
			if (!compileTimeModifiers.containsKey(op)) continue;
			for (AttributeModifier modifier : compileTimeModifiers.get(op)) {

				if (!informationMap.containsKey(modifier.getAttribute().getNbtName())) continue;

				// Get the minimum range we gave the informationMap above (the minimum values of all the modifiers
				// this module supports.
				float current = informationMap.get(modifier.getAttribute().getNbtName());

				// Buff the minimum value according to however many modifiers where applied
				float newValue = modifier.apply(current);

				// Update the map's entry to the buffed modifier value.
				informationMap.put(modifier.getAttribute().getNbtName(), newValue);

				if (ConfigValues.debugInfo)
					Wizardry.LOGGER.info(module == null ? "<null module>" : module.getNBTKey() + ": Attribute: " + modifier.getAttribute() + ": " + current + "-> " + newValue);
			}
		}

		// Output a sorted list of tags to informationTag
		informationTag = sortInformationTag(informationMap);
	}

	@Nullable
	public SpellRing getParentRing() {
		return parentRing;
	}

	/**
	 * Sets a child ring.<br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 *
	 * @param childRing the child ring.
	 */
	void setChildRing(SpellRing childRing) {
		this.childRing = childRing;
	}

	@Nullable
	public ModuleInstance getModule() {
		return module;
	}

	/**
	 * Sets a parent ring.<br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 *
	 * @param parentRing the parent ring to set
	 */
	void setParentRing(@Nullable SpellRing parentRing) {
		this.parentRing = parentRing;
	}

	public Color getPrimaryColor() {
		return primaryColor;
	}

	/**
	 * Returns the handler to invoke overrides of the whole spell chain.
	 *
	 * @return the override handler of the spell chain.
	 */
	public synchronized ModuleOverrideHandler getOverrideHandler() {
		if (lazy_overrideHandler == null) {
			if (parentRing != null)
				lazy_overrideHandler = parentRing.getOverrideHandler();
			else {
				lazy_overrideHandler = new ModuleOverrideHandler(this);
			}
		}

		return lazy_overrideHandler;
	}

	public Color getSecondaryColor() {
		return secondaryColor;
	}

	/**
	 * Sets a module.<br/>
	 * <b>NOTE</b>: Called from constructor and implicitly only by {@link SpellBuilder}.
	 *
	 * @param module the module to set
	 */
	void setModule(ModuleInstance module) {
		this.module = module;

		setPrimaryColor(module.getPrimaryColor());
		setSecondaryColor(module.getSecondaryColor());
	}

	/**
	 * Propagates color settings to parent.<br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 */
	void updateColorChain() {
		if (getParentRing() == null) return;

		getParentRing().setPrimaryColor(getPrimaryColor());
		getParentRing().setSecondaryColor(getSecondaryColor());
		getParentRing().updateColorChain();
	}

	public double getPowerMultiplier() {
		return getTrueAttributeValue(AttributeRegistry.POWER_MULTI);
	}

	public double getManaMultiplier() {
		return getTrueAttributeValue(AttributeRegistry.MANA_MULTI);
	}

	public double getBurnoutMultiplier() {
		return getTrueAttributeValue(AttributeRegistry.BURNOUT_MULTI);
	}

	/**
	 * Sets a primary color.<br/>
	 * <b>NOTE</b>: Called implicitly only by {@link SpellBuilder}.
	 *
	 * @param primaryColor the primary color to set
	 */
	void setPrimaryColor(Color primaryColor) {
		this.primaryColor = primaryColor;
		updateColorChain();
	}

	/**
	 * Sets a secondary color.<br/>
	 * <b>NOTE</b>: Called implicitly only by {@link SpellBuilder}.
	 *
	 * @param secondaryColor
	 */
	void setSecondaryColor(Color secondaryColor) {
		this.secondaryColor = secondaryColor;
	}

	/**
	 * Returns mana drain value. If spell data is passed, then the value is modified additionally by runtime data,
	 * e.g. by cape and halo attributeModifiers of caster.
	 *
	 * @param data runtime data of active spell. Can be <code>null</code>.
	 * @return mana drain value
	 */
	public double getManaDrain(SpellData data) {
		float value = FixedPointUtils.getDoubleFromNBT(informationTag, AttributeRegistry.MANA.getNbtName());
		if (data != null)
			value = data.getCastTimeValue(AttributeRegistry.MANA, value);
		return value * getManaMultiplier();
	}

	/**
	 * Returns burnout fill value. If spell data is passed, then the value is modified additionally by runtime data,
	 * e.g. by cape and halo attributeModifiers of caster.
	 *
	 * @param data runtime data of active spell. Can be <code>null</code>.
	 * @return burnout fill value
	 */
	public double getBurnoutFill(SpellData data) {
		float value = FixedPointUtils.getDoubleFromNBT(informationTag, AttributeRegistry.BURNOUT.getNbtName());
		if (data != null)
			value = data.getCastTimeValue(AttributeRegistry.BURNOUT, value);
		return value * getBurnoutMultiplier();
	}

	/**
	 * Adds a modifier module to spell ring. <br/>
	 * <b>NOTE</b>: In actual implementation, only attributeModifiers are overtaken. <br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 *
	 * @param moduleModifier the modifier module instance
	 */
	void addModifier(ModuleInstanceModifier moduleModifier) {
		moduleModifier.getAttributeModifiers().forEach(modifier -> compileTimeModifiers.put(modifier.getOperation(), new AttributeModifierSpellRing(modifier)));
	}

	/**
	 * Adds an attribute modifier to spell ring. <br/>
	 * <b>NOTE</b>: Called only by {@link SpellBuilder}.
	 *
	 * @param attributeModifier the attribute modifier
	 */
	void addModifier(AttributeModifier attributeModifier) {
		compileTimeModifiers.put(attributeModifier.getOperation(), new AttributeModifierSpellRing(attributeModifier));
	}

	public int getChargeUpTime() {
		return (int) FixedPointUtils.getDoubleFromNBT(informationTag, AttributeRegistry.CHARGEUP.getNbtName());
	}

	public int getCooldownTime(@Nullable Level world, @Nullable SpellData data) {
		if (module != null && data != null && world != null && module.getModuleClass() instanceof IOverrideCooldown)
			return ((IOverrideCooldown) module.getModuleClass()).getNewCooldown(world, data, this);

		return (int) FixedPointUtils.getDoubleFromNBT(informationTag, AttributeRegistry.COOLDOWN.getNbtName());
	}

	@Nullable
	public String getModuleReadableName() {
		return module != null ? module.getReadableName() : null;
	}

	public CompoundTag getInformationTag() {
		return informationTag;
	}

	public int getCooldownTime() {
		return getCooldownTime(null, null);
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();

		SpellRing ring = this;
		while (ring != null) {
			builder.append(ring.getModuleReadableName()).append(ring.getChildRing() == null ? "" : " > ");
			ring = ring.getChildRing();
		}

		return builder.toString();
	}

	/**
	 * All non mana, burnout, and multiplier attributeModifiers are reduced based on the caster's burnout level. This returns how much to reduce them by.
	 *
	 * @return The INVERTED burnout multiplier.
	 */
	public double getPlayerBurnoutMultiplier(Level world, SpellData data) {
		Entity caster = data.getCaster(world);
		if (caster == null || caster instanceof LivingEntity && !BaublesSupport.hasHalo((LivingEntity) caster))
			return 1;

		IManaCapability cap = ManaCapabilityProvider.getCap(caster);
		if (cap == null || cap.getMaxBurnout() <= 0) return 1;
		double multiplier = cap.getBurnout() / cap.getMaxBurnout();
		double burnoutLimit = 0.5; //TODO: Probably put this into config, limit to [0, 1)
		return Math.min(1, 1 - (multiplier - burnoutLimit) / (1 - burnoutLimit));
	}

	public synchronized UUID getUUID() {
		if (uniqueID == null) uniqueID = UUID.randomUUID();
		return uniqueID;
	}

	@Override
	public CompoundTag serializeNBT() {
		if (serializedTag == null) {
			serializedTag = internalSerializeNBT();
		}
		return serializedTag;
	}

	/**
	 * Core of {@link #serializeNBT()}. Doesn't set serializedTag.
	 *
	 * @return the serialized tag.
	 */
	private CompoundTag internalSerializeNBT() {
		CompoundTag compound = new CompoundTag();

		if (!compileTimeModifiers.isEmpty()) {
			// Retrieve all modifier compounds
			ArrayList<CompoundTag> modifierList = new ArrayList<>(compileTimeModifiers.size());
			compileTimeModifiers.forEach((op, modifier) -> {
				CompoundTag modifierCompound = new CompoundTag();

				modifierCompound.putInt("operation", modifier.getOperation().ordinal());
				modifierCompound.putString("attribute", modifier.getAttribute().getNbtName());
				FixedPointUtils.setFixedToNBT(modifierCompound, "modifier", modifier.getModifierFixed());
				modifierList.add(modifierCompound);
			});

			// Sort and store them
			ListTag attribs = sortModifierList(modifierList);
			compound.put("modifiers", attribs);
		}

		compound.put("extra", informationTag);
		compound.putString("primary_color", String.valueOf(primaryColor.getRGB()));
		compound.putString("secondary_color", String.valueOf(secondaryColor.getRGB()));

		if (childRing != null) compound.put("child_ring", this.childRing.serializeNBT());
		if (module != null) compound.putString("module", module.getNBTKey());

		compound.putString("uuid", getUUID().toString());

		return compound;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		// NOTE: Don't store nbt argument to serializedNBT. This one must be generated only by serializeNBT()

		if (nbt.contains("module")) this.module = ModuleInstance.deserialize(nbt.getString("module"));
		if (nbt.contains("extra")) informationTag = sortInformationTag(nbt.getCompound("extra"));
		if (nbt.contains("primary_color")) primaryColor = readColor(nbt, "primary_color");
		if (nbt.contains("secondary_color")) secondaryColor = readColor(nbt, "secondary_color");

		if (nbt.contains("modifiers")) {
			compileTimeModifiers.clear();
			for (Tag base : nbt.getList("modifiers", Tag.TAG_COMPOUND)) {
				if (base instanceof CompoundTag) {
					CompoundTag modifierCompound = (CompoundTag) base;
					if (modifierCompound.contains("operation") && modifierCompound.contains("attribute") && modifierCompound.contains("modifier")) {
						Operation operation = Operation.values()[Math.floorMod(modifierCompound.getInt("operation"), Operation.values().length)];
						Attribute attribute = AttributeRegistry.getAttributeFromName(modifierCompound.getString("attribute"));
						if (attribute == null) continue;

						float modifierFixed = FixedPointUtils.getFixedFromNBT(modifierCompound, "modifier");
						compileTimeModifiers.put(operation, new AttributeModifierSpellRing(attribute, modifierFixed, operation));
					}
				}
			}
		}

		if (nbt.contains("child_ring")) {
			SpellRing childRing = deserializeRing(nbt.getCompound("child_ring"));
			childRing.setParentRing(this);
			setChildRing(childRing);
		}

		if (nbt.contains("uuid")) {
			try {
				uniqueID = UUID.fromString(nbt.getString("uuid"));
			} catch (IllegalArgumentException e) {
				uniqueID = null;
			}
		}
	}

	private static Color readColor(CompoundTag nbt, String key) {
		try {
			return Color.decode(nbt.getString(key));
		} catch (NumberFormatException e) {
			return Color.WHITE;
		}
	}

	////////////////////

	/**
	 * Storage class for attribute modifiers. An extension class to {@link AttributeModifier}
	 * is necessary to store values in their fixed value form to avoid conversions and roundup errors. <br />
	 * <b>NOTE</b>: Helps to avoid using double values in NBT. As the {@link #equals(Object)} method isn't reliable for them.
	 *
	 * @author Avatair
	 */
	private static class AttributeModifierSpellRing extends AttributeModifier {

		private float modifierFixed;

		public AttributeModifierSpellRing(AttributeModifier modifier) {
			this(modifier.getAttribute(), modifier.getModifier(), modifier.getOperation());
		}

		public AttributeModifierSpellRing(Attribute attribute, float modifier, Operation op) {
			super(attribute, modifier, op);
			this.modifierFixed = FixedPointUtils.doubleToFixed(modifier);
		}

		public AttributeModifierSpellRing(Attribute attribute, long modifierFixed, Operation op) {
			super(attribute, FixedPointUtils.fixedToDouble(modifierFixed), op);
		}

		public float getModifierFixed() {
			return this.modifierFixed;
		}

		public void setModifier(float newValue) {
			this.modifierFixed = FixedPointUtils.doubleToFixed(newValue);
			super.setModifier(newValue);
		}

		@Override
		public AttributeModifier copy() {
			return new AttributeModifierSpellRing(getAttribute(), modifierFixed, getOperation());
		}
	}
}

package com.teamwizardry.wizardry.api.spell.module;

import net.minecraft.core.registries.BuiltInRegistries;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.SpellObjectManager;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorld;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorldCapability;
import com.teamwizardry.wizardry.api.events.SpellCastEvent;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellDataTypes.BlockStateCache;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRange;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.util.DefaultHashMap;
import com.teamwizardry.wizardry.common.network.PacketRenderSpell;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.*;
import java.util.List;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.BLOCKSTATE_CACHE;

/**
 * Created by Demoniaque.
 */
public abstract class ModuleInstance {

	protected final String moduleNBTKey;
	protected final ModuleFactory createdByFactory;
	protected final IModule moduleClass;
	protected final ResourceLocation icon;
	protected final List<AttributeModifier> attributeModifiers = new ArrayList<>();
	protected Map<Attribute, AttributeRange> attributeRanges;
	protected Color primaryColor;
	protected Color secondaryColor;
	protected ItemStack itemStack;
	protected ModuleInstanceModifier[] applicableModifiers = null;

	@Nullable
	public static ModuleInstance deserialize(StringTag tagString) {
		return ModuleRegistry.INSTANCE.getModule(tagString.getAsString());
	}

	@Nullable
	public static ModuleInstance deserialize(String id) {
		return ModuleRegistry.INSTANCE.getModule(id);
	}

	protected ModuleInstance(IModule moduleClass,
	                         ModuleFactory createdByFactory,
	                         String moduleName,
	                         ResourceLocation icon,
	                         ItemStack itemStack,
	                         Color primaryColor,
	                         Color secondaryColor,
	                         DefaultHashMap<Attribute, AttributeRange> attributeRanges) {
		this.moduleClass = moduleClass;
		this.createdByFactory = createdByFactory;
		this.moduleNBTKey = moduleName;
		this.icon = icon;
		this.itemStack = itemStack;
		this.primaryColor = primaryColor;
		this.secondaryColor = secondaryColor;
		this.attributeRanges = attributeRanges;
	}

	static ModuleInstance createInstance(IModule moduleClass,
	                                     ModuleFactory createdByFactory,
	                                     String subModuleID,
	                                     ResourceLocation icon,
	                                     ItemStack itemStack,
	                                     Color primaryColor,
	                                     Color secondaryColor,
	                                     DefaultHashMap<Attribute, AttributeRange> attributeRanges) {
		if (moduleClass instanceof IModuleEffect)
			return new ModuleInstanceEffect((IModuleEffect) moduleClass, createdByFactory, subModuleID, icon, itemStack, primaryColor, secondaryColor, attributeRanges);
		else if (moduleClass instanceof IModuleModifier)
			return new ModuleInstanceModifier((IModuleModifier) moduleClass, createdByFactory, subModuleID, icon, itemStack, primaryColor, secondaryColor, attributeRanges);
		else if (moduleClass instanceof IModuleEvent)
			return new ModuleInstanceEvent((IModuleEvent) moduleClass, createdByFactory, itemStack, subModuleID, icon, primaryColor, secondaryColor, attributeRanges);
		else if (moduleClass instanceof IModuleShape)
			return new ModuleInstanceShape((IModuleShape) moduleClass, createdByFactory, itemStack, subModuleID, icon, primaryColor, secondaryColor, attributeRanges);
		else
			throw new UnsupportedOperationException("Unknown module type.");
	}

	public final IModule getModuleClass() {
		return this.moduleClass;
	}

	public final ModuleFactory getFactory() {
		return this.createdByFactory;
	}

	/**
	 * Will render whatever GL code is specified here while the spell is being held by the
	 * player's hand.
	 */
	@OnlyIn(Dist.CLIENT)
	public SpellData renderVisualization(Level world, SpellData data, SpellRing ring, float partialTicks) {
		return standardRenderVisualization(data, ring, partialTicks);
	}

	public final SpellData standardRenderVisualization(SpellData data, SpellRing ring, float partialTicks) {
		return data;
	}

	@Nullable
	public final ItemStack getAvailableStack(Collection<ItemStack> stacks) {
		for (ItemStack stack : stacks) {
			if (stack.isEmpty()) continue;
			return stack;
		}
		return null;
	}

	/**
	 * Will return the blockstate if one is selected when shift right clicking on a block in the stack.
	 *
	 * @param caster gets the caster's held item for convenience.
	 */
	@Nullable
	public final BlockState getSelectedBlockState(LivingEntity caster) {
		ItemStack hand = caster.getMainHandItem();
		if (hand.isEmpty()) return null;
		if (NBTHelper.hasNBTEntry(hand, "selected")) {

			CompoundTag compound = NBTHelper.getCompound(hand, "selected");
			if (compound == null) return null;

			return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), compound);
		}

		return null;
	}

	/**
	 * Gets all of the itemstacks in the player's inventory that match a given itemstack
	 * Modified to take a blockstate instead for convenience.
	 */
	public final List<ItemStack> getAllOfStackFromInventory(Player player, BlockState state) {
		List<ItemStack> stacks = new ArrayList<>();

		Level world = player.level();
		ItemStack search = new ItemStack(state.getBlock());

		if (search.isEmpty()) return stacks;

		for (ItemStack stack : player.getInventory().items) {
			if (stack == null || stack.isEmpty()) continue;
			if (!(stack.getItem() instanceof BlockItem)) continue;

			if (!ItemStack.isSameItem(stack, search)) continue;

			stacks.add(stack);
		}

		return stacks;
	}

	/**
	 * Gets all of the itemstacks in the player's inventory that match a given itemstack
	 */
	public final List<ItemStack> getAllOfStackFromInventory(Player player, ItemStack search) {
		List<ItemStack> stacks = new ArrayList<>();

		if (search.isEmpty()) return stacks;

		for (ItemStack stack : player.getInventory().items) {
			if (stack == null || stack.isEmpty()) continue;
			if (!(stack.getItem() instanceof BlockItem)) continue;

			if (!ItemStack.isSameItem(stack, search)) continue;

			stacks.add(stack);
		}

		return stacks;
	}

	/**
	 * Convenience method for Module#getAllOfStackFromInventory
	 * Modified to take a blockstate instead for convenience.
	 */
	public final int getCountOfStackFromInventory(Player player, BlockState state) {
		Level world = player.level();
		ItemStack search = new ItemStack(state.getBlock());

		List<ItemStack> stacks = getAllOfStackFromInventory(player, search);
		int count = 0;
		for (ItemStack stack : stacks) {
			count += stack.getCount();
		}

		return count;
	}

	/**
	 * Convenience method for Module#getAllOfStackFromInventory
	 */
	public final int getCountOfStackFromInventory(Player player, ItemStack search) {
		List<ItemStack> stacks = getAllOfStackFromInventory(player, search);
		int count = 0;
		for (ItemStack stack : stacks) {
			count += stack.getCount();
		}

		return count;
	}

	/**
	 * Convenience method for Module#getAllOfStackFromInventory
	 */
	public final int getCountOfStacks(Collection<ItemStack> stacks) {
		int count = 0;
		for (ItemStack stack : stacks) {
			count += stack.getCount();
		}

		return count;
	}

	/**
	 * The type of module this module is.
	 *
	 * @return A ModuleType representing the type of module this is.
	 */
	public abstract ModuleType getModuleType();

	/**
	 * A lower case snake_case string id that reflects the module to identify it during serialization/deserialization.
	 *
	 * @return A lower case snake_case string.
	 */
	public final String getNBTKey() {
		return moduleNBTKey;
	}

	public final String getReferenceModuleID() {
		return createdByFactory.getReferenceModuleID();
	}

	@Override
	public final String toString() {
		return getNBTKey();
	}

	/**
	 * Represents the readable name of this module. Viewed in the worktable.
	 */
	public final String getReadableName() {
		return LibrarianLib.PROXY.translate(getNameKey());
	}

	/**
	 * Represents the readable name of this module. Viewed in the worktable.
	 */
	public final String getNameKey() {
		return "wizardry.spell." + moduleNBTKey + ".name";
	}

	/**
	 * The description of what this module does.
	 */
	public final String getDescription() {
		return LibrarianLib.PROXY.translate(getDescriptionKey());
	}

	/**
	 * Convenience method for renderVisualization
	 */
	public final BlockState getCachableBlockstate(Level world, BlockPos targetBlock, SpellData data) {
		BlockStateCache cacheData = data.getData(SpellData.DefaultKeys.BLOCKSTATE_CACHE);
		Map<BlockPos, BlockState> cache;

		BlockState state;
		if (cacheData != null && cacheData.getBlockStateCache() != null) {

			cache = cacheData.getBlockStateCache();
			if (cache.containsKey(targetBlock)) {
				return cache.get(targetBlock);
			} else {
				cache.put(targetBlock.immutable(), state = world.getBlockState(targetBlock));
				data.addData(BLOCKSTATE_CACHE, new BlockStateCache(cache));
			}
		} else {
			cache = new HashMap<>();
			cache.put(targetBlock.immutable(), state = world.getBlockState(targetBlock));
			data.addData(BLOCKSTATE_CACHE, new BlockStateCache(cache));
		}

		return state;
	}

	public List<String> getDetailedInfo() {
		List<String> detailedInfo = new ArrayList<>();
		for (Attribute attribute : this.attributeRanges.keySet()) {
			if (attribute.hasDetailedText())
				detailedInfo.addAll(getDetailedInfo(attribute));
		}
		return detailedInfo;
	}

	public final List<String> getDetailedInfo(Attribute attribute) {
		List<String> detailedInfo = new ArrayList<>();
		String infoKey = getDescriptionKey() + ".";
		String rangeKey = "wizardry.misc.attribute_range";
		detailedInfo.add(LibrarianLib.PROXY.translate(infoKey + attribute.getShortName()));
		detailedInfo.add("    " + LibrarianLib.PROXY.translate(rangeKey) + attributeRanges.get(attribute));
		return detailedInfo;
	}

	/**
	 * Specify all applicable modifiers that can be applied to this module. <br />
	 * <b>NOTE</b>: Don't call this method during initialization phase, as it is not guaranteed
	 * that all modules could have been parsed.
	 *
	 * @return Any set with applicable ModuleModifiers.
	 */
	@Nullable
	public ModuleInstanceModifier[] applicableModifiers() {
		// Find all registered compatible modifiers and return them. Results are cached.
		if (applicableModifiers == null) {
			LinkedList<ModuleInstanceModifier> applicableModifiersList = new LinkedList<>();
			// TODO: Replace applicable modifier list with more dynamic system
			String[] modifierNames = moduleClass.compatibleModifiers();
			if (modifierNames != null) {
				for (ModuleInstance mod : ModuleRegistry.INSTANCE.modules) {
					for (String modifier : modifierNames) {
						if (mod.getNBTKey().equals(modifier)) {
							if (!(mod instanceof ModuleInstanceModifier)) {
								// TODO: Log it!
								continue;
							}
							applicableModifiersList.add((ModuleInstanceModifier) mod);    // Expected to be of type ModuleModifier
							break;
						}
					}
				}
			}

			applicableModifiers = applicableModifiersList.toArray(new ModuleInstanceModifier[applicableModifiersList.size()]);
		}
		return applicableModifiers;
	}

	/**
	 * The description of what this module does.
	 */
	public final String getDescriptionKey() {
		return "wizardry.spell." + moduleNBTKey + ".desc";
	}

	public final Color getPrimaryColor() {
		return primaryColor;
	}

	public final double getBurnoutFill() {
		return attributeRanges.get(AttributeRegistry.BURNOUT).min;
	}

	public final int getCooldownTime() {
		return (int) attributeRanges.get(AttributeRegistry.COOLDOWN).min;
	}

	public final int getChargeupTime() {
		return (int) attributeRanges.get(AttributeRegistry.CHARGEUP).min;
	}

	public final ItemStack getItemStack() {
		return itemStack;
	}

	public final double getManaDrain() {
		return attributeRanges.get(AttributeRegistry.MANA).min;
	}

	public final double getPowerMultiplier() {
		return attributeRanges.get(AttributeRegistry.POWER_MULTI).min;
	}

	public final double getManaMultiplier() {
		return attributeRanges.get(AttributeRegistry.MANA_MULTI).min;
	}

	public final double getBurnoutMultiplier() {
		return attributeRanges.get(AttributeRegistry.BURNOUT_MULTI).min;
	}

	public final Color getSecondaryColor() {
		return secondaryColor;
	}

	public List<AttributeModifier> getAttributeModifiers() {
		return attributeModifiers;
	}

	public Map<Attribute, AttributeRange> getAttributeRanges() {
		return attributeRanges;
	}

	public final void addAttribute(AttributeModifier attribute) {
		this.attributeModifiers.add(attribute);
	}

	public final void addAttributeRange(Attribute attribute, AttributeRange range) {
		this.attributeRanges.put(attribute, range);
	}

	/**
	 * If module shouldn't be rendered when executing.
	 *
	 * @return <code>true</code> iff yes.
	 */
	public boolean ignoreResultsForRendering() {
		return false;
	}

	/**
	 * If children shouldn't be traversed after execution.
	 *
	 * @return <code>true</code> iff yes.
	 */
	public boolean shouldRunChildren() {
		return true;
	}

	/**
	 * Only return false if the spellData cannot be taxed from mana. Return true otherwise.
	 */
	public boolean run(Level world, SpellData spell, SpellRing spellRing) {
		return true;
	}

	/**
	 * This method runs client side when the spellData runs. Spawn particles here.
	 */
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, SpellData spell, SpellRing spellRing) {
	}

	/**
	 * Use this to run the module properly.
	 *
	 * @param data    The spellData associated with it.
	 * @param ring    The SpellRing made with this.
	 * @param lingers Whether this is another tick of a lingering spell.
	 * @return If the spellData has succeeded.
	 */
	public final boolean castSpell(Level world, SpellData data, SpellRing ring, boolean lingers) {
		if (world.isClientSide) return true;

		boolean success = internalCastSpell(world, data, ring);
		if (success && !lingers && moduleClass instanceof ILingeringModule lingering) {
			success = lingering.runOnStart(world, data, ring);
			if (success) WizardryWorldCapability.get(world).getSpellObjectManager().addLingering(new SpellObjectManager.LingeringObject(world, data, ring), lingering.getLingeringTime(world, data, ring));
		}

		if (success || ignoreResultsForRendering()) {
			sendRenderPacket(world, data, ring);
		}

		return success;
	}

	private boolean internalCastSpell(Level world, SpellData spell, SpellRing spellRing) {
		SpellCastEvent event = new SpellCastEvent(world, spellRing, spell);
		return !NeoForge.EVENT_BUS.post(event).isCanceled() && run(world, event.getSpellData(), event.getSpellRing());
	}

	/** Particles are hard to see from further away. */
	private static final int RENDER_RANGE = 128;

	public final void sendRenderPacket(Level world, SpellData spell, SpellRing spellRing) {
		Vec3 target = spell.getTargetWithFallback(world);

		if (target != null && PacketHandler.NETWORK.isAnyoneAround(world, target, RENDER_RANGE))
			PacketHandler.NETWORK.sendToAllAround(new PacketRenderSpell(spell, spellRing),
					new NetworkRegistry.TargetPoint(world, target.x, target.y, target.z, RENDER_RANGE));
	}

	public final StringTag serialize() {
		return StringTag.valueOf(getNBTKey());
	}

	public ResourceLocation getIconLocation() {
		if (icon == null)
			return Wizardry.location("textures/gui/worktable/icons/" + getNBTKey() + ".png");
		return icon;
	}
}

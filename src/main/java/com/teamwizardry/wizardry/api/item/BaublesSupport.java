package com.teamwizardry.wizardry.api.item;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.common.compat.CuriosSupport;
import com.teamwizardry.wizardry.common.item.ItemCape;
import com.teamwizardry.wizardry.common.item.ItemHalo;
import com.teamwizardry.wizardry.init.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Finds worn magic items: in the Curios slots if that mod is there, in the armor slots, and the pearl belt anywhere in the inventory. */
@EventBusSubscriber(modid = Wizardry.MODID)
public final class BaublesSupport {
	private static final boolean CURIOS = ModList.get().isLoaded("curios");
	private static final Predicate<ItemStack> HALO = stack -> stack.getItem() instanceof ItemHalo;
	private static final Predicate<ItemStack> CAPE = stack -> stack.is(ModItems.CAPE);
	private static final Predicate<ItemStack> BELT = stack -> stack.getItem() instanceof IPearlStorageHolder;

	private BaublesSupport() {
	}

	/** Tells Curios about the items. */
	public static void init() {
		if (CURIOS) CuriosSupport.init();
	}

	private static ItemStack findCurio(LivingEntity entity, Predicate<ItemStack> type, boolean shownOnly) {
		return CURIOS && entity instanceof Player player ? CuriosSupport.find(player, type, shownOnly) : ItemStack.EMPTY;
	}

	private static ItemStack findWorn(LivingEntity entity, Predicate<ItemStack> type, boolean shownOnly) {
		ItemStack curio = findCurio(entity, type, shownOnly);
		if (!curio.isEmpty()) return curio;
		for (ItemStack stack : entity.getArmorSlots()) if (type.test(stack)) return stack;
		return ItemStack.EMPTY;
	}

	/** The halo that gives its wearer mana, or an empty stack. */
	public static ItemStack getHalo(LivingEntity entity) {
		return findWorn(entity, HALO, false);
	}

	public static boolean hasHalo(LivingEntity entity) {
		return !getHalo(entity).isEmpty();
	}

	public static ItemStack getCape(LivingEntity entity) {
		return findWorn(entity, CAPE, false);
	}

	/** Like {@link #getHalo}, but leaves out what the wearer has hidden in the Curios screen. */
	public static ItemStack getShownHalo(LivingEntity entity) {
		return findWorn(entity, HALO, true);
	}

	public static ItemStack getShownCape(LivingEntity entity) {
		return findWorn(entity, CAPE, true);
	}

	public static ItemStack getPearlBelt(Player player) {
		ItemStack curio = findCurio(player, BELT, false);
		if (!curio.isEmpty()) return curio;
		for (ItemStack stack : player.getInventory().items) if (BELT.test(stack)) return stack;
		return BELT.test(player.getOffhandItem()) ? player.getOffhandItem() : ItemStack.EMPTY;
	}

	/** Everything in the Curios slots. */
	public static List<ItemStack> getAllBaubles(LivingEntity entity) {
		List<ItemStack> stacks = new ArrayList<>();
		findCurio(entity, stack -> {
			if (!stack.isEmpty()) stacks.add(stack);
			return false;
		}, false);
		return stacks;
	}

	/** What the worn items change about the cost of a spell. */
	public static void addModifiers(Entity entity, List<AttributeModifier> modifiers) {
		if (!(entity instanceof LivingEntity caster)) return;
		if (!getCape(caster).isEmpty()) modifiers.add(new AttributeModifier(AttributeRegistry.MANA, ItemCape.getCostMultiplier(caster), Operation.MULTIPLY));
		if (getHalo(caster).is(ModItems.CREATIVE_HALO)) {
			modifiers.add(new AttributeModifier(AttributeRegistry.MANA, 0, Operation.MULTIPLY));
			modifiers.add(new AttributeModifier(AttributeRegistry.BURNOUT, 0, Operation.MULTIPLY));
		}
	}

	/** Runs the effects of worn halos and capes. */
	@SubscribeEvent
	public static void tick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (player.level().isClientSide) return;
		if (getHalo(player).getItem() instanceof ItemHalo halo) halo.wornTick(player);
		ItemStack cape = getCape(player);
		if (cape.getItem() instanceof ItemCape item) item.wornTick(cape, player);
	}
}

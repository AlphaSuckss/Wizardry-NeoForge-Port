package com.teamwizardry.wizardry.common.command;

import java.util.concurrent.CompletableFuture;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellBuilder;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceModifier;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import com.teamwizardry.wizardry.api.spell.module.ModuleType;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.core.EventHandler;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = Wizardry.MODID)
public final class CommandWizardry {
	private CommandWizardry() {
	}

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("wizardry").requires(source -> source.hasPermission(2))
				.then(Commands.literal("listmodules").executes(CommandWizardry::listModules))
				.then(Commands.literal("genstaff").executes(context -> give(context, infuse(ItemMod.stack(ModItems.STAFF, 1, 1), randomModules())))
						.then(Commands.argument("modules", StringArgumentType.greedyString()).suggests(CommandWizardry::suggestModules)
								.executes(context -> give(context, infuse(ItemMod.stack(ModItems.STAFF, 1, 1), namedModules(context))))))
				.then(Commands.literal("genpearl").executes(context -> give(context, infuse(new ItemStack(ModItems.PEARL_NACRE), randomModules())))
						.then(Commands.argument("modules", StringArgumentType.greedyString()).suggests(CommandWizardry::suggestModules)
								.executes(context -> give(context, infuse(new ItemStack(ModItems.PEARL_NACRE), namedModules(context))))))
				.then(Commands.literal("genmaxcape").executes(context -> {
					ItemStack cape = new ItemStack(ModItems.CAPE);
					NBTHelper.setInt(cape, "maxTick", 1000000);
					return give(context, cape);
				}))
				.then(Commands.literal("tpunderworld").executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					EventHandler.sendToUnderworld(player);
					player.addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 100, 0, true, false));
					return 1;
				}))
				.then(Commands.literal("debug").then(Commands.argument("module", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(ModuleRegistry.INSTANCE.modules.stream().map(ModuleInstance::getNBTKey), builder))
						.executes(CommandWizardry::debug))));
	}

	private static void tell(CommandContext<CommandSourceStack> context, String line) {
		context.getSource().sendSuccess(() -> Component.literal(line), false);
	}

	private static int give(CommandContext<CommandSourceStack> context, ItemStack stack) throws CommandSyntaxException {
		ItemHandlerHelper.giveItemToPlayer(context.getSource().getPlayerOrException(), stack);
		return 1;
	}

	private static List<ModuleInstance> randomModules() {
		List<ModuleInstance> result = new ArrayList<>();
		for (ModuleType type : List.of(ModuleType.SHAPE, ModuleType.EFFECT)) {
			List<ModuleInstance> modules = ModuleRegistry.INSTANCE.getModules(type);
			result.add(modules.get(RandUtil.nextInt(modules.size())));
		}
		return result;
	}

	/** Modules by id with spaces between them, such as {@code shape_beam effect_burn}. */
	private static List<ModuleInstance> namedModules(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		List<ModuleInstance> result = new ArrayList<>();
		for (String id : StringArgumentType.getString(context, "modules").trim().split(" +")) {
			ModuleInstance module = ModuleRegistry.INSTANCE.getModule(id);
			if (module == null) throw new SimpleCommandExceptionType(Component.translatable("wizardry.command.debug.module_not_found")).create();
			result.add(module);
		}
		return result;
	}

	private static CompletableFuture<Suggestions> suggestModules(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
		SuggestionsBuilder last = builder.createOffset(builder.getStart() + builder.getRemaining().lastIndexOf(' ') + 1);
		return SharedSuggestionProvider.suggest(ModuleRegistry.INSTANCE.modules.stream().map(ModuleInstance::getNBTKey), last);
	}

	private static ItemStack infuse(ItemStack stack, List<ModuleInstance> modules) {
		List<ItemStack> recipe = new ArrayList<>();
		for (ModuleInstance module : modules) recipe.add(module.getItemStack());
		recipe.add(new ItemStack(ModItems.DEVIL_DUST));
		ListTag list = new ListTag();
		for (SpellRing ring : new SpellBuilder(recipe, 1).getSpell()) list.add(ring.serializeNBT());
		NBTHelper.setList(stack, NBTConstants.NBT.SPELL, list);
		NBTHelper.setBoolean(stack, "infused", true);
		return stack;
	}

	private static int listModules(CommandContext<CommandSourceStack> context) {
		tell(context, "§e ________________________________________________\\\\");
		tell(context, "§e | §7Module List");
		for (ModuleInstance module : ModuleRegistry.INSTANCE.modules) tell(context, "§e | |_ §a" + module.getNBTKey() + "§r: §7" + module.getReadableName());
		tell(context, "§e |________________________________________________//");
		return ModuleRegistry.INSTANCE.modules.size();
	}

	private static String color(Color color) {
		return "§c" + color.getRed() + "§7, §a" + color.getGreen() + "§7, §9" + color.getBlue();
	}

	private static int debug(CommandContext<CommandSourceStack> context) {
		ModuleInstance module = ModuleRegistry.INSTANCE.getModule(StringArgumentType.getString(context, "module"));
		if (module == null) {
			context.getSource().sendFailure(Component.translatable("wizardry.command.debug.module_not_found"));
			return 0;
		}
		Map<String, Object> values = new LinkedHashMap<>();
		values.put("Description", module.getDescription());
		values.put("Item Stack", module.getItemStack().getHoverName().getString());
		values.put("Burnout Fill", module.getBurnoutFill());
		values.put("Burnout Multiplier", module.getBurnoutMultiplier());
		values.put("Mana Drain", module.getManaDrain());
		values.put("Mana Multiplier", module.getManaMultiplier());
		values.put("Power Multiplier", module.getPowerMultiplier());
		values.put("Charge Up Time", module.getChargeupTime());
		values.put("Cooldown Time", module.getCooldownTime());
		values.put("Primary Color", color(module.getPrimaryColor()));
		values.put("Secondary Color", color(module.getSecondaryColor()));
		tell(context, "§e ________________________________________________\\\\");
		tell(context, "§e | §7Module " + module.getReadableName() + ":");
		values.forEach((name, value) -> tell(context, "§e |  |_ §a" + name + " §7| " + value));
		if (!module.getAttributeModifiers().isEmpty()) tell(context, "§e |  |_ §aDefault AttributeRegistry");
		for (AttributeModifier modifier : module.getAttributeModifiers()) tell(context, "§e |  |  |_ §7" + modifier);
		ModuleInstanceModifier[] modifiers = module.applicableModifiers();
		if (modifiers != null) {
			tell(context, "§e |  |_ §aApplicable Modifiers");
			for (ModuleInstanceModifier modifier : modifiers) tell(context, "§e |     |_ §2" + modifier.getNBTKey());
		}
		tell(context, "§e |________________________________________________//");
		return 1;
	}
}

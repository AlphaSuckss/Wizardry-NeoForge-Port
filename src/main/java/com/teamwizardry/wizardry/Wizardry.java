package com.teamwizardry.wizardry;

import net.neoforged.neoforge.fluids.DispenseFluidContainer;
import net.minecraft.world.level.block.DispenserBlock;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.plugin.WizardryPlugin;
import com.teamwizardry.wizardry.api.spell.ProcessData;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import com.teamwizardry.wizardry.client.core.ClientSetup;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.common.module.effects.ModuleEffectLeap;
import com.teamwizardry.wizardry.common.module.effects.ModuleEffectTimeSlow;
import com.teamwizardry.wizardry.common.module.effects.bounce.PacketAddBouncyBlock;
import com.teamwizardry.wizardry.common.module.effects.bounce.PacketBounce;
import com.teamwizardry.wizardry.common.network.*;
import com.teamwizardry.wizardry.common.network.pearlswapping.*;
import com.teamwizardry.wizardry.common.network.capability.*;
import com.teamwizardry.wizardry.init.*;
import com.teamwizardry.wizardry.init.plugin.PluginLoaderContext;
import com.teamwizardry.wizardry.lib.features.config.AnnotatedConfig;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.ServiceLoader;

@Mod(Wizardry.MODID)
public class Wizardry {
	public static final String MODID = "wizardry";
	public static final String MODNAME = "Wizardry";
	public static final Logger LOGGER = LoggerFactory.getLogger(MODNAME);

	private static final List<Class<? extends PacketBase>> TO_SERVER = List.of(PacketSendSpellToBook.class, PacketSyncWorktable.class, PacketBookPage.class, PacketBounce.class,
			PacketRemovePearlFromBelt.class, PacketSuccPearlsToStorageHolder.class, PacketSwapPearl.class);
	private static final List<Class<? extends PacketBase>> TO_CLIENT = List.of(PacketRenderSpell.class, PacketExplode.class, PacketRenderLightningBolt.class,
			PacketSyncCooldown.class, PacketDevilDustFizzle.class, PacketAddBouncyBlock.class, PacketSyncVanish.class, PacketUpdateManaCap.class,
			PacketUpdateMiscCapToClient.class, PacketUpdatePearlGUI.class);

	public Wizardry(IEventBus modBus, ModContainer container, Dist dist) {
		AnnotatedConfig.register(container, modBus, ModConfig.Type.COMMON, ConfigValues.class);

		modBus.addListener(Wizardry::register);
		ModPotions.EFFECTS.register(modBus);
		modBus.addListener(ModEntities::attributes);
		modBus.addListener(ModCapabilities::registerBlocks);
		modBus.addListener(Wizardry::setup);

		for (Class<? extends PacketBase> packet : TO_SERVER) PacketHandler.register(packet, MessageContext.Side.SERVER);
		for (Class<? extends PacketBase> packet : TO_CLIENT) PacketHandler.register(packet, MessageContext.Side.CLIENT);
		modBus.addListener(PacketHandler::registerPayloads);

		new SpellData.DefaultKeys();
		NeoForge.EVENT_BUS.register(new ModuleEffectLeap());

		if (dist.isClient()) ClientSetup.init(modBus, container);
	}

	private static void register(RegisterEvent event) {
		ModBlocks.register(event);
		ModFluids.register(event);
		ModTiles.register(event);
		ModCapabilities.register(event);
		ModDataComponents.register(event);
		ModItems.register(event);
		ModEntities.register(event);
		ModTab.register(event);
		ModSounds.register(event);
		ModRecipes.register(event);
		ModWorldGen.register(event);
	}

	private static void setup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			ModBlocks.setup();
			for (ModFluids.ModFluid fluid : List.of(ModFluids.MANA, ModFluids.NACRE)) DispenserBlock.registerBehavior(fluid.source.getBucket(), DispenseFluidContainer.getInstance());
			ModStructures.init();
			BaublesSupport.init();

			PluginLoaderContext context = new PluginLoaderContext();
			for (WizardryPlugin plugin : ServiceLoader.load(WizardryPlugin.class, Wizardry.class.getClassLoader())) plugin.onInit(context);

			ProcessData.INSTANCE.registerAnnotatedDataTypes();
			ModuleRegistry.INSTANCE.loadUnprocessedModules();
			ModuleRegistry.INSTANCE.loadOverrideDefaults();
			ModuleRegistry.INSTANCE.loadModules();
		});
	}

	public static ResourceLocation location(String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}
}

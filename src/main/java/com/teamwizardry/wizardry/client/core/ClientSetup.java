package com.teamwizardry.wizardry.client.core;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ClientConfigValues;
import com.teamwizardry.wizardry.client.render.UnderworldEffects;
import com.teamwizardry.wizardry.client.render.block.*;
import com.teamwizardry.wizardry.client.render.entity.RenderHaloInfusionItem;
import com.teamwizardry.wizardry.client.render.entity.RenderSpirit;
import com.teamwizardry.wizardry.client.render.entity.RenderSummonZombie;
import com.teamwizardry.wizardry.client.render.entity.RenderUnicorn;
import com.teamwizardry.wizardry.client.render.item.RenderHaloEntity;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.common.item.ItemLevitationOrb;
import com.teamwizardry.wizardry.common.item.ItemOrb;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.config.AnnotatedConfig;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.FoliageColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.function.BiFunction;

/** Everything the client has to register at startup. */
public final class ClientSetup {
	private ClientSetup() {
	}

	public static void init(IEventBus modBus, ModContainer container) {
		AnnotatedConfig.register(container, modBus, ModConfig.Type.CLIENT, ClientConfigValues.class);
		modBus.addListener(ClientSetup::setup);
		modBus.addListener(ClientSetup::registerRenderers);
		modBus.addListener(ClientSetup::addLayers);
		modBus.addListener(ClientSetup::registerColors);
		modBus.addListener(ClientSetup::registerBlockColors);
		modBus.addListener(ClientSetup::registerFluids);
		modBus.addListener(ClientSetup::registerSky);
		NeoForge.EVENT_BUS.addListener(ClientSetup::holdStill);
	}

	private static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			ResourceLocation variant = Wizardry.location("variant");
			for (Item item : ModItems.all())
				if (item instanceof ItemMod mod && mod.getVariants().length > 1) ItemProperties.register(item, variant, (stack, level, entity, seed) -> ItemMod.getVariant(stack));
			ItemProperties.register(ModItems.ORB, Wizardry.location("fill"), (stack, level, entity, seed) -> ItemOrb.getFill(stack));
			ItemProperties.register(ModItems.LEVITATION_ORB, Wizardry.location("fill"), (stack, level, entity, seed) -> ItemLevitationOrb.getFill(stack));
			ItemProperties.register(ModItems.PEARL_BELT, Wizardry.location("slot"), (stack, level, entity, seed) -> ModItems.PEARL_BELT.getShownPearls(stack));
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(ModEntities.BOMB, NoopRenderer::new);
		event.registerEntityRenderer(ModEntities.SPELL_PROJECTILE, NoopRenderer::new);
		event.registerEntityRenderer(ModEntities.LIGHTNING_PROJECTILE, NoopRenderer::new);
		event.registerEntityRenderer(ModEntities.JUMP_PAD, NoopRenderer::new);
		// Fairies are drawn together, see RenderFairy.
		event.registerEntityRenderer(ModEntities.FAIRY, NoopRenderer::new);
		event.registerEntityRenderer(ModEntities.HALO_INFUSION_ITEM, RenderHaloInfusionItem::new);
		event.registerEntityRenderer(ModEntities.SPIRIT_BLIGHT, RenderSpirit::new);
		event.registerEntityRenderer(ModEntities.SPIRIT_WIGHT, RenderSpirit::new);
		event.registerEntityRenderer(ModEntities.UNICORN, RenderUnicorn::new);
		event.registerEntityRenderer(ModEntities.SUMMON_ZOMBIE, RenderSummonZombie::new);
		event.registerEntityRenderer(ModEntities.BURNABLE_ITEM, ItemEntityRenderer::new);

		event.registerBlockEntityRenderer(ModTiles.CRAFTING_PLATE, context -> new TileRenderer<>(TileCraftingPlateRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.HALO_INFUSER, context -> new TileRenderer<>(TileHaloInfuserRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.JAR, context -> new TileRenderer<>(TileJarRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.LIGHT, context -> new TileRenderer<>(TileLightRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.MANA_BATTERY, context -> new TileRenderer<>(TileManaBatteryRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.MANA_MAGNET, context -> new TileRenderer<>(TileManaMagnetRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.ORB_HOLDER, context -> new TileRenderer<>(TileOrbHolderRenderer::new));
		event.registerBlockEntityRenderer(ModTiles.UNDERWORLD_PORTAL, context -> new TheEndPortalRenderer<>(context) {
			// A whole block, unlike the End's.
			@Override
			protected float getOffsetUp() {
				return 1;
			}

			@Override
			protected float getOffsetDown() {
				return 0;
			}
		});
	}

	private static void addLayers(EntityRenderersEvent.AddLayers event) {
		for (PlayerSkin.Model skin : event.getSkins()) addHalo(event.getSkin(skin));
		for (EntityType<?> type : event.getEntityTypes()) addHalo(event.getRenderer(type));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addHalo(EntityRenderer<?> renderer) {
		if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HeadedModel) addHaloLayer(living);
	}

	private static <T extends LivingEntity, M extends EntityModel<T> & HeadedModel> void addHaloLayer(LivingEntityRenderer<T, M> renderer) {
		renderer.addLayer(new RenderHaloEntity<>(renderer));
	}

	private static void registerColors(RegisterColorHandlersEvent.Item event) {
		event.register((stack, layer) -> FastColor.ARGB32.opaque(FoliageColor.getDefaultColor()), ModBlocks.WISDOM_LEAVES);
		for (Item item : ModItems.all()) {
			BiFunction<net.minecraft.world.item.ItemStack, Integer, Integer> colors = item instanceof IItemColorProvider provider ? provider.getItemColorFunction() : null;
			if (colors != null) event.register((stack, layer) -> FastColor.ARGB32.opaque(colors.apply(stack, layer)), item);
		}
	}

	private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, world, pos, layer) -> world != null && pos != null ? BiomeColors.getAverageFoliageColor(world, pos) : FoliageColor.getDefaultColor(), ModBlocks.WISDOM_LEAVES);
	}

	private static void registerFluids(RegisterClientExtensionsEvent event) {
		for (ModFluids.ModFluid fluid : List.of(ModFluids.MANA, ModFluids.NACRE)) {
			ResourceLocation still = Wizardry.location("fluid/" + fluid.texture + "_still");
			ResourceLocation flowing = Wizardry.location("fluid/" + fluid.texture + "_flowing");
			event.registerFluidType(new IClientFluidTypeExtensions() {
				@Override
				public ResourceLocation getStillTexture() {
					return still;
				}

				@Override
				public ResourceLocation getFlowingTexture() {
					return flowing;
				}
			}, fluid.type);
		}
	}

	private static void registerSky(RegisterDimensionSpecialEffectsEvent event) {
		event.register(UnderworldEffects.ID, new UnderworldEffects());
	}

	/** Nobody walks, jumps or sneaks while sealed. */
	private static void holdStill(MovementInputUpdateEvent event) {
		if (!event.getEntity().hasEffect(ModPotions.NULL_MOVEMENT)) return;
		Input input = event.getInput();
		input.leftImpulse = 0;
		input.forwardImpulse = 0;
		input.up = input.down = input.left = input.right = false;
		input.jumping = input.shiftKeyDown = false;
	}
}

package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.tile.TileCraftingPlate;
import com.teamwizardry.wizardry.common.tile.TileHaloInfuser;
import com.teamwizardry.wizardry.common.tile.TileJar;
import com.teamwizardry.wizardry.common.tile.TileLight;
import com.teamwizardry.wizardry.common.tile.TileMagiciansWorktable;
import com.teamwizardry.wizardry.common.tile.TileManaBattery;
import com.teamwizardry.wizardry.common.tile.TileManaMagnet;
import com.teamwizardry.wizardry.common.tile.TileOrbHolder;
import com.teamwizardry.wizardry.common.tile.TileUnderworldPortal;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class ModTiles {
	public static BlockEntityType<TileCraftingPlate> CRAFTING_PLATE;
	public static BlockEntityType<TileHaloInfuser> HALO_INFUSER;
	public static BlockEntityType<TileJar> JAR;
	public static BlockEntityType<TileLight> LIGHT;
	public static BlockEntityType<TileMagiciansWorktable> MAGICIANS_WORKTABLE;
	public static BlockEntityType<TileManaBattery> MANA_BATTERY;
	public static BlockEntityType<TileManaMagnet> MANA_MAGNET;
	public static BlockEntityType<TileOrbHolder> ORB_HOLDER;
	public static BlockEntityType<TileUnderworldPortal> UNDERWORLD_PORTAL;

	private ModTiles() {
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
			CRAFTING_PLATE = add(helper, "crafting_plate", TileCraftingPlate::new, ModBlocks.CRAFTING_PLATE);
			HALO_INFUSER = add(helper, "halo_infuser", TileHaloInfuser::new, ModBlocks.ALTAR_SACRAMENT, ModBlocks.ALTAR_CONFESSION);
			JAR = add(helper, "jar", TileJar::new, ModBlocks.JAR);
			LIGHT = add(helper, "light", TileLight::new, ModBlocks.LIGHT);
			MAGICIANS_WORKTABLE = add(helper, "magicians_worktable", TileMagiciansWorktable::new, ModBlocks.MAGICIANS_WORKTABLE);
			MANA_BATTERY = add(helper, "mana_battery", TileManaBattery::new, ModBlocks.MANA_BATTERY, ModBlocks.CREATIVE_MANA_BATTERY);
			MANA_MAGNET = add(helper, "mana_magnet", TileManaMagnet::new, ModBlocks.MANA_MAGNET);
			ORB_HOLDER = add(helper, "pedestal", TileOrbHolder::new, ModBlocks.PEARL_HOLDER);
			UNDERWORLD_PORTAL = add(helper, "underworld_portal", TileUnderworldPortal::new, ModBlocks.UNDERWORLD_PORTAL);
		});
	}

	private static <T extends BlockEntity> BlockEntityType<T> add(RegisterEvent.RegisterHelper<BlockEntityType<?>> helper, String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		BlockEntityType<T> type = BlockEntityType.Builder.of(factory, blocks).build(null);
		helper.register(Wizardry.location(name), type);
		return type;
	}
}

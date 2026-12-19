package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.common.block.BlockCloud;
import com.teamwizardry.wizardry.common.block.BlockCraftingPlate;
import com.teamwizardry.wizardry.common.block.BlockFakeAir;
import com.teamwizardry.wizardry.common.block.BlockHaloAltar;
import com.teamwizardry.wizardry.common.block.BlockJar;
import com.teamwizardry.wizardry.common.block.BlockLight;
import com.teamwizardry.wizardry.common.block.BlockMagiciansWorktable;
import com.teamwizardry.wizardry.common.block.BlockManaBattery;
import com.teamwizardry.wizardry.common.block.BlockManaMagnet;
import com.teamwizardry.wizardry.common.block.BlockOrbHolder;
import com.teamwizardry.wizardry.common.block.BlockTorikkiGrass;
import com.teamwizardry.wizardry.common.block.BlockUnderworldTeleporter;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ModBlocks {
	private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();

	public static Block CRAFTING_PLATE;
	public static Block MAGICIANS_WORKTABLE;
	public static Block MANA_BATTERY;
	public static Block CREATIVE_MANA_BATTERY;
	public static Block PEARL_HOLDER;
	public static Block ALTAR_SACRAMENT;
	public static Block ALTAR_CONFESSION;
	public static Block CLOUD;
	public static Block MANA_MAGNET;
	public static Block LIGHT;
	public static Block JAR;
	public static Block FAKE_AIR;
	public static Block NACRE;
	public static Block NACRE_BRICK;
	public static Block WISDOM_LEAVES;
	public static Block WISDOM_WOOD_LOG;
	public static Block WISDOM_WOOD_PLANKS;
	public static Block WISDOM_WOOD_SLAB;
	public static Block WISDOM_WOOD_STAIRS;
	public static Block WISDOM_WOOD_TRAPDOOR;
	public static Block WISDOM_WOOD_DOOR;
	public static Block WISDOM_WOOD_FENCE;
	public static Block WISDOM_WOOD_FENCE_GATE;
	public static Block WISDOM_WOOD_PIGMENTED_PLANKS;
	public static Block WISDOM_SAPLING;
	public static Block UNDERWORLD_PORTAL;
	public static Block TORIKKI_GRASS;

	private static final TreeGrower WISDOM_TREE = new TreeGrower(Wizardry.MODID + ":wisdom", Optional.empty(),
			Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Wizardry.location("wisdom_tree"))), Optional.empty());

	private ModBlocks() {
	}

	private static <T extends Block> T add(String name, T block) {
		BLOCKS.put(name, block);
		return block;
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).sound(SoundType.WOOD).ignitedByLava().strength(2, 5);
	}

	private static BlockBehaviour.Properties machine() {
		return wood().strength(2, 15).noOcclusion().forceSolidOn();
	}

	private static void init() {
		ModFluids.init();
		ModFluids.MANA.addBlock(BLOCKS);
		ModFluids.NACRE.addBlock(BLOCKS);

		CRAFTING_PLATE = add("crafting_plate", new BlockCraftingPlate(machine().lightLevel(s -> 15)));
		MAGICIANS_WORKTABLE = add("magicians_worktable", new BlockMagiciansWorktable(machine()));
		MANA_BATTERY = add("mana_battery", new BlockManaBattery(battery()));
		CREATIVE_MANA_BATTERY = add("creative_mana_battery", new BlockManaBattery(battery()));
		PEARL_HOLDER = add("pearl_holder", new BlockOrbHolder(machine()));
		ALTAR_SACRAMENT = add("altar_sacrament", new BlockHaloAltar(machine().lightLevel(s -> 15)));
		ALTAR_CONFESSION = add("altar_confession", new BlockHaloAltar(machine().lightLevel(s -> 15)));
		CLOUD = add("cloud", new BlockCloud(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5f).sound(SoundType.WOOL).noOcclusion()
				.lightLevel(state -> state.getValue(BlockCloud.HAS_LIGHT_VALUE) ? 15 : 0).isValidSpawn((state, world, pos, type) -> true)));
		NACRE = add("nacre_block", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.5f).requiresCorrectToolForDrops()));
		NACRE_BRICK = add("nacre_block_brick", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.6f).requiresCorrectToolForDrops()));
		MANA_MAGNET = add("mana_magnet", new BlockManaMagnet(machine()));
		LIGHT = add("light", new BlockLight(BlockBehaviour.Properties.of().sound(SoundType.WOOL).instabreak().noCollission().noOcclusion().noLootTable().lightLevel(s -> 15).pushReaction(PushReaction.DESTROY)));
		JAR = add("jar_block", new BlockJar(BlockBehaviour.Properties.of().sound(SoundType.GLASS).strength(0.3f, 1.5f).noOcclusion().forceSolidOn().noLootTable()
				.lightLevel(state -> state.getValue(BlockJar.LIGHT)).pushReaction(PushReaction.BLOCK)));
		FAKE_AIR = add("fake_air", new BlockFakeAir(BlockBehaviour.Properties.of().forceSolidOn().noCollission().noOcclusion().noLootTable().strength(-1, 3600000).pushReaction(PushReaction.BLOCK)
				.isValidSpawn((state, world, pos, type) -> false)));
		WISDOM_LEAVES = add("wisdom_leaves", new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
		WISDOM_WOOD_LOG = add("wisdom_wood_log", new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
		WISDOM_WOOD_PLANKS = add("wisdom_wood_planks", new Block(wood()));
		WISDOM_WOOD_SLAB = add("wisdom_wood_slab", new SlabBlock(wood()));
		WISDOM_WOOD_STAIRS = add("wisdom_wood_stairs", new StairBlock(WISDOM_WOOD_PLANKS.defaultBlockState(), wood()));
		WISDOM_WOOD_TRAPDOOR = add("wisdom_wood_trapdoor", new TrapDoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR)));
		WISDOM_WOOD_DOOR = add("wisdom_wood_door", new DoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR)));
		WISDOM_WOOD_FENCE = add("wisdom_wood_fence", new FenceBlock(wood()));
		WISDOM_WOOD_FENCE_GATE = add("wisdom_wood_fence_gate", new FenceGateBlock(WoodType.OAK, wood()));
		WISDOM_WOOD_PIGMENTED_PLANKS = add("wisdom_wood_pigmented_planks", new Block(wood()));
		WISDOM_SAPLING = add("wisdom_sapling", new SaplingBlock(WISDOM_TREE, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
		UNDERWORLD_PORTAL = add("underworld_portal", new BlockUnderworldTeleporter(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noCollission().forceSolidOn().noLootTable().lightLevel(s -> 15).pushReaction(PushReaction.BLOCK)));
		TORIKKI_GRASS = add("torikki_grass", new BlockTorikkiGrass(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).strength(0.6f, 3)));
	}

	private static BlockBehaviour.Properties battery() {
		return BlockBehaviour.Properties.of().sound(SoundType.GLASS).instabreak().noOcclusion().forceSolidOn().lightLevel(s -> 15);
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.BLOCK, helper -> {
			init();
			BLOCKS.forEach((name, block) -> helper.register(Wizardry.location(name), block));
		});
		event.register(Registries.ITEM, helper -> BLOCKS.forEach((name, block) -> {
			if (block == JAR || block == LIGHT || block == FAKE_AIR || block == UNDERWORLD_PORTAL || block instanceof LiquidBlock) return;
			Item.Properties properties = new Item.Properties();
			if (block instanceof IStructure || block == MAGICIANS_WORKTABLE) properties.stacksTo(1);
			if (block == WISDOM_SAPLING) properties.rarity(Rarity.UNCOMMON);
			Item item = block == WISDOM_WOOD_DOOR ? new DoubleHighBlockItem(block, properties) : new BlockItem(block, properties);
			helper.register(Wizardry.location(name), item);
			ModTab.add(item);
		}));
	}

	public static void setup() {
		FireBlock fire = (FireBlock) Blocks.FIRE;
		for (Block block : List.of(WISDOM_WOOD_PLANKS, WISDOM_WOOD_PIGMENTED_PLANKS, WISDOM_WOOD_SLAB, WISDOM_WOOD_STAIRS, WISDOM_WOOD_FENCE, WISDOM_WOOD_FENCE_GATE)) fire.setFlammable(block, 5, 20);
		fire.setFlammable(WISDOM_WOOD_LOG, 5, 5);
		fire.setFlammable(WISDOM_LEAVES, 30, 60);
	}
}

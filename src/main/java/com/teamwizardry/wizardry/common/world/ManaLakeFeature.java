package com.teamwizardry.wizardry.common.world;

import java.util.List;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A small lake of mana on the surface, with wisdom trees around it. */
public class ManaLakeFeature extends Feature<NoneFeatureConfiguration> {
	public static final ResourceKey<ConfiguredFeature<?, ?>> WISDOM_TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE, Wizardry.location("wisdom_tree"));
	private static final int WIDTH = 16;
	private static final int HEIGHT = 8;

	public ManaLakeFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	private static boolean isLake(boolean[] lake, int x, int y, int z) {
		return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT && z >= 0 && z < WIDTH && lake[(x * WIDTH + z) * HEIGHT + y];
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel world = context.level();
		RandomSource rand = context.random();
		String dimension = world.getLevel().dimension().location().toString();
		if (List.of(ConfigValues.manaPoolDimWhitelist).contains(dimension) == ConfigValues.isDimBlacklist) return false;
		if (ConfigValues.manaPoolRarity <= 0 || rand.nextInt(ConfigValues.manaPoolRarity) != 0) return false;

		int lowest = Integer.MAX_VALUE;
		for (int x = 0; x < WIDTH; x++)
			for (int z = 0; z < WIDTH; z++) lowest = Math.min(lowest, world.getHeight(Heightmap.Types.WORLD_SURFACE, context.origin().getX() + x, context.origin().getZ() + z));
		BlockPos position = context.origin().atY(lowest - rand.nextInt(2) - 4);
		if (position.getY() <= world.getMinBuildHeight() + 4) return false;

		boolean[] lake = new boolean[WIDTH * WIDTH * HEIGHT];
		int blobs = rand.nextInt(4) + 4;
		for (int i = 0; i < blobs; i++) {
			double sizeX = rand.nextDouble() * 6 + 3;
			double sizeY = rand.nextDouble() * 4 + 2;
			double sizeZ = rand.nextDouble() * 6 + 3;
			double centerX = rand.nextDouble() * (16 - sizeX - 2) + 1 + sizeX / 2;
			double centerY = rand.nextDouble() * (8 - sizeY - 4) + 2 + sizeY / 2;
			double centerZ = rand.nextDouble() * (16 - sizeZ - 2) + 1 + sizeZ / 2;
			for (int x = 1; x < 15; x++)
				for (int z = 1; z < 15; z++)
					for (int y = 1; y < 7; y++) {
						double dx = (x - centerX) / (sizeX / 2);
						double dy = (y - centerY) / (sizeY / 2);
						double dz = (z - centerZ) / (sizeZ / 2);
						if (dx * dx + dy * dy + dz * dz < 1) lake[(x * WIDTH + z) * HEIGHT + y] = true;
					}
		}

		Block mana = ModFluids.MANA.getActualBlock();
		for (int x = 0; x < WIDTH; x++)
			for (int z = 0; z < WIDTH; z++)
				for (int y = 0; y < HEIGHT; y++) {
					boolean edge = !isLake(lake, x, y, z) && (isLake(lake, x + 1, y, z) || isLake(lake, x - 1, y, z) || isLake(lake, x, y, z + 1) || isLake(lake, x, y, z - 1) || isLake(lake, x, y + 1, z) || isLake(lake, x, y - 1, z));
					if (!edge) continue;
					BlockState state = world.getBlockState(position.offset(x, y, z));
					if (y >= 4 ? state.liquid() : !state.isSolid() && !state.is(mana)) return false;
				}

		for (int x = 0; x < WIDTH; x++)
			for (int z = 0; z < WIDTH; z++)
				for (int y = 0; y < HEIGHT; y++)
					if (isLake(lake, x, y, z)) {
						BlockPos pos = position.offset(x, y, z);
						world.setBlock(pos, y >= 4 ? Blocks.CAVE_AIR.defaultBlockState() : mana.defaultBlockState(), Block.UPDATE_CLIENTS);
						if (y >= 4) markAboveForPostProcessing(world, pos);
					}

		ConfiguredFeature<?, ?> tree = world.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(WISDOM_TREE);
		for (int x = 0; x < WIDTH; x++)
			for (int z = 0; z < WIDTH; z++)
				for (int y = 4; y < HEIGHT; y++) {
					if (!isLake(lake, x, y, z)) continue;
					BlockPos ground = position.offset(x, y - 1, z);
					if (!world.getBlockState(ground).is(Blocks.DIRT) || world.getBrightness(LightLayer.SKY, ground.above()) <= 0 && !world.canSeeSkyFromBelowWater(ground.above())) continue;
					world.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
					if (tree != null && rand.nextInt(3) == 0) tree.place(world, context.chunkGenerator(), rand, ground.above());
				}
		return true;
	}
}

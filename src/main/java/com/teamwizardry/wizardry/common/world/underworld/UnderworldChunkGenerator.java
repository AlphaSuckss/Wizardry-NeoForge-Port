package com.teamwizardry.wizardry.common.world.underworld;

import net.minecraft.world.level.StructureManager;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamwizardry.wizardry.common.block.BlockCloud;
import com.teamwizardry.wizardry.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** A layer of clouds in the middle of nothing, and the platform where players arrive. */
public class UnderworldChunkGenerator extends ChunkGenerator {
	public static final MapCodec<UnderworldChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
			instance.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource)).apply(instance, UnderworldChunkGenerator::new));
	private static final int HEIGHT = 256;

	private SimplexNoise[] upper = createNoise(0);
	private SimplexNoise[] lower = createNoise(1);

	public UnderworldChunkGenerator(BiomeSource biomeSource) {
		super(biomeSource);
	}

	private static SimplexNoise[] createNoise(long seed) {
		RandomSource random = RandomSource.create(seed);
		SimplexNoise[] levels = new SimplexNoise[4];
		for (int i = 0; i < levels.length; i++) levels[i] = new SimplexNoise(random);
		return levels;
	}

	private static double getValue(SimplexNoise[] levels, double x, double z) {
		double value = 0;
		double frequency = 1;
		for (SimplexNoise level : levels) {
			value += level.getValue(x * frequency, z * frequency) / frequency;
			frequency /= 2;
		}
		return value;
	}

	private int bottom(int x, int z) {
		return Mth.clamp((int) (getValue(lower, x / 16.0, z / 16.0) * 1.75 + 105), 1, HEIGHT - 1);
	}

	private int top(int x, int z) {
		return Mth.clamp((int) (getValue(upper, x / 12.0, z / 12.0) * 0.5 + 102), 1, HEIGHT - 1);
	}

	@Override
	public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState randomState, long seed) {
		// The only place where a chunk generator gets to know the seed.
		upper = createNoise(seed);
		lower = createNoise(seed ^ 0x5DEECE66DL);
		return super.createState(structures, randomState, seed);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
		Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState cloud = ModBlocks.CLOUD.defaultBlockState();
		for (int x = 0; x < 16; x++)
			for (int z = 0; z < 16; z++) {
				int worldX = chunk.getPos().getBlockX(x);
				int worldZ = chunk.getPos().getBlockZ(z);
				int bottom = bottom(worldX, worldZ);
				int top = top(worldX, worldZ);
				for (int y = bottom; y <= top; y++) set(chunk, pos.set(worldX, y, worldZ), cloud.setValue(BlockCloud.HAS_LIGHT_VALUE, y == bottom), oceanFloor, surface);
				if (worldX < -3 || worldX > 2 || worldZ < -3 || worldZ > 2) continue;
				set(chunk, pos.set(worldX, 100, worldZ), Blocks.OBSIDIAN.defaultBlockState(), oceanFloor, surface);
				if (worldX >= -1 && worldX <= 0 && worldZ >= -1 && worldZ <= 0) set(chunk, pos.set(worldX, 101, worldZ), Blocks.TORCH.defaultBlockState(), oceanFloor, surface);
			}
		return CompletableFuture.completedFuture(chunk);
	}

	private static void set(ChunkAccess chunk, BlockPos pos, BlockState state, Heightmap oceanFloor, Heightmap surface) {
		chunk.setBlockState(pos, state, false);
		oceanFloor.update(pos.getX() & 15, pos.getY(), pos.getZ() & 15, state);
		surface.update(pos.getX() & 15, pos.getY(), pos.getZ() & 15, state);
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
		int top = top(x, z);
		return top >= bottom(x, z) ? top + 1 : level.getMinBuildHeight();
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		BlockState[] states = new BlockState[HEIGHT];
		Arrays.fill(states, Blocks.AIR.defaultBlockState());
		for (int y = bottom(x, z); y <= top(x, z); y++) states[y] = ModBlocks.CLOUD.defaultBlockState();
		return new NoiseColumn(0, states);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
	}

	@Override
	public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
	}

	@Override
	public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion level) {
	}

	@Override
	public int getMinY() {
		return 0;
	}

	@Override
	public int getGenDepth() {
		return HEIGHT;
	}

	@Override
	public int getSeaLevel() {
		return 0;
	}
}

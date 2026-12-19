package com.teamwizardry.wizardry.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.property.Properties;

public class BlockTorikkiGrass extends Block implements BonemealableBlock {
	public BlockTorikkiGrass(Properties properties) {
		super(properties);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand) {
		int light = world.getMaxLocalRawBrightness(pos.above());
		if (light < 4 && world.getBlockState(pos.above()).getLightBlock(world, pos.above()) > 2) {
			world.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
		} else if (light >= 9) {
			for (int i = 0; i < 4; ++i) {
				BlockPos target = pos.offset(rand.nextInt(3) - 1, rand.nextInt(5) - 3, rand.nextInt(3) - 1);
				if (world.isLoaded(target) && world.getBlockState(target).is(Blocks.DIRT) && world.getMaxLocalRawBrightness(target.above()) >= 4
						&& world.getBlockState(target.above()).getLightBlock(world, target.above()) <= 2)
					world.setBlockAndUpdate(target, defaultBlockState());
			}
		}
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state) {
		return world.getBlockState(pos.above()).isAir();
	}

	@Override
	public boolean isBonemealSuccess(Level world, RandomSource rand, BlockPos pos, BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel world, RandomSource rand, BlockPos pos, BlockState state) {
		((BonemealableBlock) Blocks.GRASS_BLOCK).performBonemeal(world, rand, pos, state);
	}
}

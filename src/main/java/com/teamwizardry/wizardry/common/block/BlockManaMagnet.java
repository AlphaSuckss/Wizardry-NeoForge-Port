package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.common.tile.TileManaMagnet;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.property.Properties;

public class BlockManaMagnet extends BlockModContainer {
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 9, 15);

	public BlockManaMagnet(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileManaMagnet(pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}

package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.api.util.TeleportUtil;
import com.teamwizardry.wizardry.common.tile.TileUnderworldPortal;
import com.teamwizardry.wizardry.init.ModDimensions;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.property.Properties;

public class BlockUnderworldTeleporter extends BlockModContainer {
	public BlockUnderworldTeleporter(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileUnderworldPortal(pos, state);
	}

	@Override
	protected void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
		if (!world.isClientSide && entity.canUsePortal(false)) TeleportUtil.teleportToDimension(entity, ModDimensions.UNDERWORLD, 0, 300, 0);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return false;
	}
}

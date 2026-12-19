package com.teamwizardry.wizardry.mixin;

import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.common.potion.PotionPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Phasing entities only collide with the block they stand on. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"), cancellable = true)
	private void wizardry$phase(BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
		if (!(context instanceof EntityCollisionContext entityContext) || !PotionPhase.isPhasing(entityContext.getEntity())) return;
		VoxelShape shape = cir.getReturnValue();
		if (shape.isEmpty() || BlockUtils.isBlockBlacklistedInPhaseEffect(((BlockState) (Object) this).getBlock())) return;
		if (entityContext.getEntity().isShiftKeyDown() || !context.isAbove(shape, pos, false)) cir.setReturnValue(Shapes.empty());
	}
}

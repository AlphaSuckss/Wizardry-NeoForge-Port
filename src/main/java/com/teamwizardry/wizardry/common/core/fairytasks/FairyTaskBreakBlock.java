package com.teamwizardry.wizardry.common.core.fairytasks;

import com.teamwizardry.wizardry.api.StateGraph;
import com.teamwizardry.wizardry.api.entity.fairy.fairytasks.FairyTask;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class FairyTaskBreakBlock extends FairyTask {

	private final StateGraph<EntityFairy> graph = new StateGraph.Builder<EntityFairy>()
			.runWhile(fairy -> true, entityFairyBuilder -> entityFairyBuilder
					.run(fairy -> {
						if (fairy.isMoving()) return false;

						return !breakBlock(fairy);
					})
					.wait(10))
			.build();

	private static boolean breakBlock(EntityFairy fairy) {
		Vec3 lookTarget = fairy.getLookTarget();
		if (lookTarget == null) return false;

		HitResult trace = new RayTrace(fairy.level(), lookTarget, fairy.position(), 3)
				.setReturnLastUncollidableBlock(false)
				.setEntityFilter(input -> input != null && !input.equals(fairy))
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		if (trace instanceof BlockHitResult hit && trace.getType() == HitResult.Type.BLOCK) {
			ServerPlayer player = BlockUtils.makeBreaker(fairy.level(), fairy.blockPosition(), null);
			//	player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
			return BlockUtils.breakBlock(fairy.level(), hit.getBlockPos(), fairy.level().getBlockState(hit.getBlockPos()), player);
		}
		return false;
	}


	@Override
	public int getPriority() {
		return 0;
	}

	@Override
	public void onStart(EntityFairy fairy) {

	}

	@Override
	public void onTick(EntityFairy fairy) {
		graph.offer(fairy);
	}

	@Override
	public void onForceTrigger(EntityFairy fairy) {
		breakBlock(fairy);
	}

	@Override
	public void onEnd(EntityFairy fairy) {

	}

	@Override
	public void onConfigure(EntityFairy fairy, @Nullable BlockPos targetBlock, @Nullable Entity targetEntity, Vec3 lookVec) {

	}
}

package com.teamwizardry.wizardry.api.entity.fairy.fairytasks;

import com.teamwizardry.wizardry.common.entity.EntityFairy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public abstract class FairyTask {

	/**
	 * The higher, the more priority this task will take.
	 */
	public abstract int getPriority();

	/**
	 * When the fairy accepts the task, this runs
	 */
	public abstract void onStart(EntityFairy fairy);

	/**
	 * Will tick every tick the fairy ticks with this task.
	 */
	public abstract void onTick(EntityFairy fairy);

	/**
	 * Will run when the fairy accepts a different task.
	 */
	public abstract void onEnd(EntityFairy fairy);

	@Nullable
	protected static EntityFairy getChainedFairy(EntityFairy fairy) {
		UUID attached = fairy.getChainedFairy();
		return attached != null && fairy.level() instanceof ServerLevel world && world.getEntity(attached) instanceof EntityFairy other && !other.isRemoved() ? other : null;
	}

	protected static boolean isPriorityTaken(EntityFairy fairy) {
		EntityFairy attached = getChainedFairy(fairy);
		return attached != null && attached.fairyTaskController.getTask().getPriority() > fairy.fairyTaskController.getTask().getPriority();
	}

	public abstract void onForceTrigger(EntityFairy fairy);

	/**
	 * You may add additional processing to the fairy whenever it is reconfigured with a bell.
	 *
	 * @param fairy       The fairy entity.
	 * @param targetBlock The target block configured to. Can be null (target entity instead).
	 * @param lookVec     The target look vector set to. This can be the same as before, but can also change.
	 */
	public abstract void onConfigure(EntityFairy fairy, @Nullable BlockPos targetBlock, @Nullable Entity targetEntity, Vec3 lookVec);
}

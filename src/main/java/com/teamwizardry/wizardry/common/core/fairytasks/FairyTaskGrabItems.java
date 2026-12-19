package com.teamwizardry.wizardry.common.core.fairytasks;

import java.util.Comparator;
import com.teamwizardry.wizardry.api.StateGraph;
import com.teamwizardry.wizardry.api.entity.fairy.fairytasks.FairyTask;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class FairyTaskGrabItems extends FairyTask {

	private final StateGraph<EntityFairy> graph = new StateGraph.Builder<EntityFairy>()
			.runWhile(fairy -> true, entityFairyBuilder -> entityFairyBuilder
					.run(fairy -> {
						if (fairy.isMoving()) return false;

						ItemEntity farthestItem = getFarthestStack(fairy);
						if (farthestItem == null || farthestItem.distanceToSqr(fairy) < 1) return false;

						if (isPriorityTaken(fairy)) {
							// The other task drops the item when it gets there.
							if (!fairy.getDataHeldItem().isEmpty()) return false;
							pickUp(fairy, farthestItem);
						} else fairy.flyTo(farthestItem.blockPosition());

						return true;
					})


					.run(fairy -> {
						if (fairy.isMoving()) return false;
						if (fairy.originPos == null) return false;

						if (isPriorityTaken(fairy)) return true;

						ItemEntity closestItem = getClosestStack(fairy);
						if (closestItem == null) return false;

						popItemFromHand(fairy);
						pickUp(fairy, closestItem);
						fairy.flyTo(fairy.originPos);
						return true;

					})

					.run(fairy -> {
						if (fairy.isMoving()) return false;
						if (isPriorityTaken(fairy)) return true;

						popItemFromHand(fairy);
						return true;
					})

					.wait(5))

			.build();

	private static List<ItemEntity> getEntityItems(EntityFairy fairy) {
		return fairy.level().getEntitiesOfClass(ItemEntity.class, new AABB(fairy.blockPosition()).inflate(3), input -> !input.hasPickUpDelay());
	}

	@Nullable
	private static ItemEntity getClosestStack(EntityFairy fairy) {
		return getEntityItems(fairy).stream().min(Comparator.comparingDouble(item -> item.distanceToSqr(fairy))).orElse(null);
	}

	@Nullable
	private static ItemEntity getFarthestStack(EntityFairy fairy) {
		return getEntityItems(fairy).stream().max(Comparator.comparingDouble(item -> item.distanceToSqr(fairy))).orElse(null);
	}

	private static void pickUp(EntityFairy fairy, ItemEntity item) {
		fairy.setDataHeldItem(item.getItem().copy());
		item.discard();
	}

	private static void popItemFromHand(EntityFairy fairy) {
		ItemStack heldItem = fairy.getDataHeldItem();
		if (heldItem.isEmpty()) return;

		ItemEntity entityItem = new ItemEntity(fairy.level(), fairy.getX(), fairy.getY(), fairy.getZ(), heldItem.copy());
		entityItem.setDeltaMovement(0, entityItem.getDeltaMovement().y, entityItem.getDeltaMovement().z);
		entityItem.setDeltaMovement(entityItem.getDeltaMovement().x, 0, entityItem.getDeltaMovement().z);
		entityItem.setDeltaMovement(entityItem.getDeltaMovement().x, entityItem.getDeltaMovement().y, 0);
		entityItem.setPickUpDelay(50);
		if (fairy.level().addFreshEntity(entityItem)) {
			fairy.setDataHeldItem(ItemStack.EMPTY);
		}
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

		popItemFromHand(fairy);
	}

	@Override
	public void onEnd(EntityFairy fairy) {
		popItemFromHand(fairy);

	}

	@Override
	public void onConfigure(EntityFairy fairy, @Nullable BlockPos targetBlock, @Nullable Entity targetEntity, Vec3 lookVec) {

	}
}

package com.teamwizardry.wizardry.common.entity.ai;

import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

public class FairyMoveHelper extends MoveControl {
	public FairyMoveHelper(Mob mob) {
		super(mob);
	}

	@Override
	public void tick() {
		if (operation != Operation.MOVE_TO) return;
		Vec3 way = new Vec3(wantedX, wantedY, wantedZ).subtract(mob.position());
		if (way.length() < mob.getBoundingBox().getSize()) {
			operation = Operation.WAIT;
			return;
		}
		mob.setDeltaMovement(mob.getDeltaMovement().add(way.normalize().scale(0.05 * speedModifier)));
		Vec3 facing = mob.getTarget() == null ? mob.getDeltaMovement() : mob.getTarget().position().subtract(mob.position());
		mob.setYRot((float) -Mth.atan2(facing.x, facing.z) * Mth.RAD_TO_DEG);
		mob.yBodyRot = mob.getYRot();
	}
}

package com.teamwizardry.wizardry.common.entity.ai;

import com.teamwizardry.wizardry.common.entity.EntityBackupZombie;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class EntityAILivingAttack extends MeleeAttackGoal {
	private final EntityBackupZombie zombie;
	private int raiseArmTicks;

	public EntityAILivingAttack(EntityBackupZombie zombie, double speed, boolean longMemory) {
		super(zombie, speed, longMemory);
		this.zombie = zombie;
	}

	@Override
	public void start() {
		super.start();
		raiseArmTicks = 0;
	}

	@Override
	public void stop() {
		super.stop();
		zombie.setArmsRaised(false);
	}

	@Override
	public void tick() {
		super.tick();
		zombie.setArmsRaised(++raiseArmTicks >= 5 && getTicksUntilNextAttack() < getAttackInterval() / 2);
	}
}

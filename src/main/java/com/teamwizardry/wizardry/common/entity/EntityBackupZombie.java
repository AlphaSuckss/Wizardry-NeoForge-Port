package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.api.capability.world.WizardryWorldCapability;
import com.teamwizardry.wizardry.common.entity.ai.EntityAIFollowPlayer;
import com.teamwizardry.wizardry.common.entity.ai.EntityAILivingAttack;
import com.teamwizardry.wizardry.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/** A zombie that a spell calls to fight for its caster for a while. */
public class EntityBackupZombie extends Monster {
	private static final EntityDataAccessor<Boolean> ARMS_RAISED = SynchedEntityData.defineId(EntityBackupZombie.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(EntityBackupZombie.class, EntityDataSerializers.OPTIONAL_UUID);
	private int time;

	public EntityBackupZombie(EntityType<? extends EntityBackupZombie> type, Level level) {
		super(type, level);
	}

	public EntityBackupZombie(Level level, LivingEntity owner, int time) {
		this(ModEntities.SUMMON_ZOMBIE, level);
		this.time = time;
		entityData.set(OWNER, Optional.of(owner.getUUID()));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 35).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ARMOR, 2);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ARMS_RAISED, false);
		builder.define(OWNER, Optional.empty());
	}

	/** It belongs to the world its caster called it in, which counts it. */
	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return false;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new EntityAILivingAttack(this, 1, false));
		goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(6, new EntityAIFollowPlayer(this, 1, 10, 2));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(ZombifiedPiglin.class));
		targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, 10, false, false, target -> !isFriend(target)));
	}

	private boolean isFriend(Entity entity) {
		UUID owner = getOwner();
		return owner != null && (owner.equals(entity.getUUID()) || entity instanceof EntityBackupZombie zombie && owner.equals(zombie.getOwner()));
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !isFriend(target) && super.canAttack(target);
	}

	public boolean isArmsRaised() {
		return entityData.get(ARMS_RAISED);
	}

	public void setArmsRaised(boolean armsRaised) {
		entityData.set(ARMS_RAISED, armsRaised);
	}

	@Nullable
	public UUID getOwner() {
		return entityData.get(OWNER).orElse(null);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide || isNoAi()) return;
		if (--time <= 0) discard();
		if (getLastHurtByMob() != null && isFriend(getLastHurtByMob())) setLastHurtByMob(null);
	}

	@Override
	public void remove(RemovalReason reason) {
		// The caster may call another one, whichever way this one is gone.
		if (!level().isClientSide && !isRemoved() && reason.shouldDestroy() && getOwner() != null) WizardryWorldCapability.get(level()).decBackupCount(getOwner());
		super.remove(reason);
	}

	@Override
	public boolean doHurtTarget(Entity entity) {
		if (!super.doHurtTarget(entity)) return false;
		float difficulty = level().getCurrentDifficultyAt(blockPosition()).getEffectiveDifficulty();
		if (getMainHandItem().isEmpty() && isOnFire() && random.nextFloat() < difficulty * 0.3f) entity.igniteForSeconds(2 * (int) difficulty);
		return true;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ZOMBIE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ZOMBIE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ZOMBIE_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.ZOMBIE_STEP, 0.15f, 1);
	}

	@Override
	protected boolean shouldDropLoot() {
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.putInt("time", time);
		if (getOwner() != null) compound.putUUID("owner", getOwner());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		time = compound.getInt("time");
		if (compound.hasUUID("owner")) entityData.set(OWNER, Optional.of(compound.getUUID("owner")));
	}
}

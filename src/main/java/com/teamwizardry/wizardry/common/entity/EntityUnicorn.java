package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.entity.ai.EntityAIUnicornCharge;
import com.teamwizardry.wizardry.common.entity.ai.WizardryFlyablePathNavigator;
import com.teamwizardry.wizardry.init.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityUnicorn extends Monster implements FlyingAnimal {
	public boolean isCharging = false;
	public int prepareChargeTicks = 0;
	private int shieldCooldown = 0;

	public EntityUnicorn(EntityType<? extends EntityUnicorn> type, Level level) {
		super(type, level);
		moveControl = new FlyingMoveControl(this, 10, false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.FLYING_SPEED, 0.3).add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.ATTACK_DAMAGE, 5);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WizardryFlyablePathNavigator(this, level);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new EntityAIUnicornCharge(this, 3, 20, 5));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 2, false));
		goalSelector.addGoal(2, new FloatGoal(this));
		goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 2));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		targetSelector.addGoal(0, new HurtByTargetGoal(this));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	public boolean isFlying() {
		return !onGround();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide || isNoAi() || isRemoved()) return;
		fallDistance = 0;
		Vec3 motion = getDeltaMovement();
		if (navigation.isDone() && !onGround() && motion.y < 0) setDeltaMovement(motion.x, 0, motion.z);
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
		int looting = source.getWeaponItem() == null ? 0 : source.getWeaponItem().getEnchantmentLevel(level.registryAccess().holderOrThrow(Enchantments.LOOTING));
		if (RandUtil.nextInt(8) <= looting) spawnAtLocation(new ItemStack(ModItems.UNICORN_HORN), RandUtil.nextFloat());
		spawnAtLocation(new ItemStack(Items.LEATHER, RandUtil.nextInt(3 + looting)), RandUtil.nextFloat());
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.putInt("shield_cooldown", shieldCooldown);
		compound.putBoolean("is_charging", isCharging);
		compound.putInt("prepare_charge_ticks", prepareChargeTicks);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		shieldCooldown = compound.getInt("shield_cooldown");
		isCharging = compound.getBoolean("is_charging");
		prepareChargeTicks = compound.getInt("prepare_charge_ticks");
	}
}

package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

public class EntityBomb extends ThrowableProjectile {
	/** 0 pulls everything in, 1 throws everything away. */
	private static final EntityDataAccessor<Integer> DATA_BOMB_TYPE = SynchedEntityData.defineId(EntityBomb.class, EntityDataSerializers.INT);

	public EntityBomb(EntityType<? extends EntityBomb> type, Level level) {
		super(type, level);
	}

	public EntityBomb(Level level, LivingEntity thrower) {
		super(ModEntities.BOMB, thrower, level);
	}

	public void setBombItem(ItemStack bomb) {
		entityData.set(DATA_BOMB_TYPE, ItemMod.getVariant(bomb));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_BOMB_TYPE, 0);
	}

	private Color getColor() {
		if (entityData.get(DATA_BOMB_TYPE) == 1) return RandUtil.nextBoolean() ? Color.CYAN : Color.BLUE;
		return RandUtil.nextBoolean() ? Color.RED : Color.ORANGE;
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (level().isClientSide) return;
		PosUtils.boom(level(), position(), null, 10, entityData.get(DATA_BOMB_TYPE) == 0);
		level().broadcastEntityEvent(this, EntityEvent.DEATH);
		discard();
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id != EntityEvent.DEATH) {
			super.handleEntityEvent(id);
			return;
		}
		boolean pull = entityData.get(DATA_BOMB_TYPE) == 0;
		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setCollision(true);
		glitter.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.03, -0.04), 0));
		glitter.setCanBounce(true);
		glitter.enableMotionCalculation();
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position()), 500, 0, (i, build) -> {
			build.setMotion(Vec3.ZERO);
			build.setLifetime(RandUtil.nextInt(50, 100));
			build.setAlphaFunction(new InterpFloatInOut(RandUtil.nextFloat(), RandUtil.nextFloat()));
			build.setScale(RandUtil.nextFloat(0.2f, 1));
			double radius = pull ? RandUtil.nextDouble(20, 40) : RandUtil.nextDouble(1, 3);
			double theta = 2 * Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			Vec3 offset = new Vec3(r * Math.cos(theta), RandUtil.nextDouble(-radius, radius), r * Math.sin(theta));
			if (pull) {
				build.setPositionOffset(offset);
				build.addMotion(offset.scale(-1 / RandUtil.nextDouble(10, 30)));
			} else build.addMotion(offset);
			build.setColor(getColor());
		});
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide) return;
		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setAlphaFunction(new InterpFloatInOut(0f, 0.3f));
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.enableMotionCalculation();
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.setAcceleration(new Vec3(0, -0.015, 0));
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position().add(getDeltaMovement())), 10, 0, (i, build) -> {
			build.setScaleFunction(new InterpScale((float) RandUtil.nextDouble(0.3, 0.8), 0));
			build.setLifetime(RandUtil.nextInt(40, 60));
			build.addMotion(new Vec3(RandUtil.nextDouble(-0.03, 0.03), RandUtil.nextDouble(-0.01, 0.05), RandUtil.nextDouble(-0.03, 0.03)));
			build.setColor(getColor());
		});

		ParticleBuilder glow = new ParticleBuilder(20);
		glow.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glow.setAlphaFunction(new InterpFloatInOut(0f, 1f));
		ParticleSpawner.spawn(glow, level(), new StaticInterp<>(position()), 10, 0, (i, build) -> {
			build.setScale(RandUtil.nextFloat(0.5f, 2));
			build.setLifetime(RandUtil.nextInt(5, 10));
			build.setColor(getColor());
		});
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		entityData.set(DATA_BOMB_TYPE, compound.getInt("bomb_type"));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.putInt("bomb_type", entityData.get(DATA_BOMB_TYPE));
	}
}

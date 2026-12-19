package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

/** A spot of fairy dust that lifts whoever stands in it. */
public class EntityJumpPad extends Entity {
	public EntityJumpPad(EntityType<? extends EntityJumpPad> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	private static Color randomColor(int min) {
		return new Color(RandUtil.nextInt(min, 255), RandUtil.nextInt(min, 255), RandUtil.nextInt(min, 255), RandUtil.nextInt(min, 255));
	}

	@Override
	public void tick() {
		super.tick();
		if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -0.08, 0).scale(0.98));
		move(MoverType.SELF, getDeltaMovement());
		if (!level().isClientSide && tickCount > 100) discard();

		for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox(), EntitySelector.NO_SPECTATORS)) {
			entity.setDeltaMovement(entity.getDeltaMovement().add(0, 0.35, 0));
			entity.fallDistance = 0;
			PosUtils.allowFloating(entity);
			if (level().isClientSide) LibParticles.AIR_THROTTLE(level(), entity.position(), entity.getDeltaMovement().normalize().scale(0.5), randomColor(100), randomColor(100), 0.5);
		}
		if (level().isClientSide) tickParticles();
	}

	private void tickParticles() {
		ParticleBuilder glitter = new ParticleBuilder(RandUtil.nextInt(30, 50));
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setAlphaFunction(new InterpFloatInOut(0.9f, 0.9f));
		glitter.disableMotionCalculation();
		glitter.setCollision(true);
		glitter.setColor(randomColor(70));
		glitter.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.8f, 1f), 0f));
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position()), 1, 1, (i, build) -> {
			double theta = 2 * Math.PI * RandUtil.nextFloat();
			double r = RandUtil.nextFloat();
			build.setPositionOffset(new Vec3(r * Math.cos(theta), 0.1, r * Math.sin(theta)));
			if (RandUtil.nextBoolean()) build.setMotion(new Vec3(0, RandUtil.nextDouble(0.01, 0.05), 0));
		});
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		tickCount = compound.getInt("age");
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		compound.putInt("age", tickCount);
	}
}

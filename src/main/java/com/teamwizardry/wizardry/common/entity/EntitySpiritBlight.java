package com.teamwizardry.wizardry.common.entity;

import net.minecraft.world.phys.AABB;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

public class EntitySpiritBlight extends EntitySpirit {
	/** Changes now and then, and moves the arms and particles to a new random place. */
	public static final EntityDataAccessor<Integer> DATA_SHIFT_SEED = SynchedEntityData.defineId(EntitySpiritBlight.class, EntityDataSerializers.INT);
	private static final Color COLOR = new Color(0xf404d4);

	public EntitySpiritBlight(EntityType<? extends EntitySpiritBlight> type, Level level) {
		super(type, level, 0.05);
		if (!level.isClientSide) setShiftSeed(RandUtil.nextInt(100, 100000));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 75).add(Attributes.MAX_HEALTH, 3);
	}

	private void setShiftSeed(int seed) {
		entityData.set(DATA_SHIFT_SEED, seed);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SHIFT_SEED, 100);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(3);
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	protected void tickServer() {
		if (RandUtil.nextInt(10) != 0) return;
		setShiftSeed(RandUtil.nextInt(1000, 100000000));
		playSound(ModSounds.ZAP, 0.3f, RandUtil.nextFloat(1.5f, 2));
	}

	@Override
	protected void tickParticles(boolean angry, boolean playerNear) {
		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setAlphaFunction(new InterpFloatInOut(1f, 1f));
		glitter.setColor(COLOR);

		RandUtilSeed seed = new RandUtilSeed(entityData.get(DATA_SHIFT_SEED));
		Vec3 offset = new Vec3(seed.nextDouble(-3, 3), seed.nextDouble(-3, 3), seed.nextDouble(-3, 3));
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(getEyePosition().add(offset)), 10, 0, (i, build) -> {
			double theta = 2 * Math.PI * RandUtil.nextFloat();
			double r = 0.1 * RandUtil.nextFloat();
			build.setLifetime(RandUtil.nextInt(10, 40));
			build.setScaleFunction(new InterpScale(0, (float) RandUtil.nextDouble(3, 4)));
			build.setPositionOffset(new Vec3(r * Math.cos(theta), RandUtil.nextDouble(0, 0.2), r * Math.sin(theta)));
			if (RandUtil.nextInt(15) == 0) build.addMotion(new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.03, 0), RandUtil.nextDouble(-0.01, 0.01)));
		});
	}

	@Override
	protected Color getParticleColor() {
		return COLOR;
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		if (compound.contains("shift_seed")) setShiftSeed(compound.getInt("shift_seed"));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.putInt("shift_seed", entityData.get(DATA_SHIFT_SEED));
	}
}

package com.teamwizardry.wizardry.common.entity.projectile;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.common.module.shapes.IShapeOverrides;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class EntitySpellProjectile extends Entity {
	private static final EntityDataAccessor<CompoundTag> SPELL_DATA = SynchedEntityData.defineId(EntitySpellProjectile.class, EntityDataSerializers.COMPOUND_TAG);
	private static final EntityDataAccessor<CompoundTag> SPELL_RING = SynchedEntityData.defineId(EntitySpellProjectile.class, EntityDataSerializers.COMPOUND_TAG);
	private static final EntityDataAccessor<Boolean> RENDER = SynchedEntityData.defineId(EntitySpellProjectile.class, EntityDataSerializers.BOOLEAN);
	private float speed;
	private float gravity;
	private float distance;

	public EntitySpellProjectile(EntityType<? extends EntitySpellProjectile> type, Level level) {
		super(type, level);
	}

	public EntitySpellProjectile(Level level, SpellRing spellRing, SpellData spellData, float dist, float speed, float gravity, boolean render) {
		this(ModEntities.SPELL_PROJECTILE, level, spellRing, spellData, dist, speed, gravity, render);
	}

	protected EntitySpellProjectile(EntityType<? extends EntitySpellProjectile> type, Level level, SpellRing spellRing, SpellData spellData, float dist, float speed, float gravity, boolean render) {
		this(type, level);
		this.speed = speed;
		this.gravity = gravity;
		distance = dist;
		entityData.set(SPELL_DATA, spellData.serializeNBT());
		entityData.set(SPELL_RING, spellRing.serializeNBT());
		entityData.set(RENDER, render);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SPELL_DATA, new CompoundTag());
		builder.define(SPELL_RING, new CompoundTag());
		builder.define(RENDER, true);
	}

	/** Read once, until the server sends something else. */
	private CompoundTag dataTag, ringTag;
	private SpellData spellData;
	private SpellRing spellRing;

	protected SpellData getSpellData() {
		CompoundTag tag = entityData.get(SPELL_DATA);
		if (tag != dataTag) {
			spellData = SpellData.deserializeData(tag);
			dataTag = tag;
		}
		return spellData;
	}

	protected SpellRing getSpellRing() {
		CompoundTag tag = entityData.get(SPELL_RING);
		if (tag != ringTag) {
			spellRing = SpellRing.deserializeRing(tag);
			ringTag = tag;
		}
		return spellRing;
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved()) return;
		if (entityData.get(SPELL_RING).isEmpty() || getSpellRing().getModule() == null) {
			if (!level().isClientSide) discard();
			return;
		}
		SpellRing spellRing = getSpellRing();
		SpellData spellData = getSpellData();

		if (level().isClientSide) {
			if (entityData.get(RENDER)) tickParticles(spellRing, spellData);
			return;
		}

		Vec3 origin = spellData.getOrigin(level());
		setXRot(spellData.getPitch());
		setYRot(spellData.getYaw());
		Vec3 look = spellData.getData(SpellData.DefaultKeys.LOOK);
		if (look == null) {
			discard();
			return;
		}

		if (origin == null || position().distanceTo(origin) > distance) {
			spellData.processBlock(blockPosition(), Direction.getNearest(look.x, look.y, look.z), position());
			goBoom(spellRing, spellData);
			return;
		}

		Entity caster = spellData.getCaster(level());
		if (horizontalCollision || verticalCollision) {
			spellData.processTrace(new RayTrace(level(), look, position(), 5).setEntityFilter(entity -> entity != this && entity != caster).trace(), position());
			goBoom(spellRing, spellData);
			return;
		}

		setDeltaMovement(look.scale(speed));
		move(MoverType.SELF, getDeltaMovement());

		// Mobs do not have to be hit exactly, and spell projectiles pass through each other.
		List<Entity> entities = level().getEntities(this, getBoundingBox().inflate(0.75, 0.5, 0.75), entity -> entity != caster && !(entity instanceof EntitySpellProjectile) && entity.isAlive() && !entity.isSpectator() && (caster == null || !entity.isPassengerOfSameVehicle(caster)));
		if (entities.isEmpty()) return;
		for (Entity entity : entities) spellData.processEntity(entity, false);
		HitResult result = new RayTrace(level(), look, position(), 1).setEntityFilter(entity -> entity != this && entity != caster).trace();
		if (result instanceof EntityHitResult) spellData.processTrace(result, position());
		goBoom(spellRing, spellData);
	}

	protected void tickParticles(SpellRing spellRing, SpellData spellData) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderProjectile(level(), spellData, spellRing)) return;

		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.enableMotionCalculation();
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.setColorFunction(new InterpColorHSV(spellRing.getPrimaryColor(), spellRing.getSecondaryColor()));
		glitter.setAcceleration(new Vec3(0, -0.015, 0));
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position().add(getDeltaMovement())), 5, 0, (i, build) -> {
			build.setScaleFunction(new InterpScale((float) RandUtil.nextDouble(0.3, 0.8), 0));
			build.setLifetime(RandUtil.nextInt(40, 60));
			build.addMotion(new Vec3(RandUtil.nextDouble(-0.03, 0.03), RandUtil.nextDouble(-0.01, 0.05), RandUtil.nextDouble(-0.03, 0.03)));
		});

		glitter.disableMotionCalculation();
		glitter.setMotion(Vec3.ZERO);
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position()), 5, 0, (i, build) -> {
			build.setScaleFunction(new InterpScale(RandUtil.nextFloat(1f, 2), 0));
			build.setLifetime(RandUtil.nextInt(5, 10));
		});
	}

	protected void goBoom(SpellRing spellRing, SpellData data) {
		setDeltaMovement(Vec3.ZERO);
		if (spellRing.getChildRing() != null) spellRing.getChildRing().runSpellRing(level(), data, true);
		if (entityData.get(RENDER))
			PacketHandler.NETWORK.sendToAllAround(new PacketExplode(position(), spellRing.getPrimaryColor(), spellRing.getSecondaryColor(), 0.3, 0.3, RandUtil.nextInt(30, 50), 10, 25, true), new NetworkRegistry.TargetPoint(level(), position(), 512));
		discard();
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 4096;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		entityData.set(SPELL_RING, compound.getCompound("spell_ring"));
		entityData.set(SPELL_DATA, compound.getCompound("spell_data"));
		entityData.set(RENDER, compound.getBoolean("render"));
		gravity = compound.getFloat("gravity");
		speed = compound.getFloat("speed");
		distance = compound.getFloat("distance");
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		compound.put("spell_ring", entityData.get(SPELL_RING).copy());
		compound.put("spell_data", entityData.get(SPELL_DATA).copy());
		compound.putBoolean("render", entityData.get(RENDER));
		compound.putFloat("gravity", gravity);
		compound.putFloat("speed", speed);
		compound.putFloat("distance", distance);
	}
}

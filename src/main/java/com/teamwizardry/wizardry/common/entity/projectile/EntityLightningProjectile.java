package com.teamwizardry.wizardry.common.entity.projectile;

import org.jetbrains.annotations.Nullable;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.common.module.effects.lightning.ModuleEffectLightning;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A projectile that throws lightning around it as it flies. */
public class EntityLightningProjectile extends EntitySpellProjectile {
	private CompoundTag childRing = new CompoundTag();
	@Nullable
	private SpellRing child;

	public EntityLightningProjectile(EntityType<? extends EntityLightningProjectile> type, Level level) {
		super(type, level);
	}

	public EntityLightningProjectile(Level level, SpellRing spellRing, SpellRing childRing, SpellData spellData, float dist, float speed, float gravity) {
		super(ModEntities.LIGHTNING_PROJECTILE, level, spellRing, spellData, dist, speed, gravity, true);
		this.childRing = childRing.serializeNBT();
	}

	private SpellRing getChild() {
		if (child == null) child = SpellRing.deserializeRing(childRing);
		return child;
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved() || level().isClientSide || childRing.isEmpty()) return;
		SpellData data = getSpellData();
		SpellRing ring = getChild();
		Vec3 look = data.getData(SpellData.DefaultKeys.LOOK);
		if (ring.getModule() == null || look == null) return;

		double range = ring.getAttributeValue(level(), AttributeRegistry.RANGE, data);
		double potency = ring.getAttributeValue(level(), AttributeRegistry.POTENCY, data);
		double duration = ring.getAttributeValue(level(), AttributeRegistry.DURATION, data);
		double maxPotency = ring.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).max;

		RandUtilSeed rand = new RandUtilSeed(RandUtil.nextLong(100, 100000));
		float pitch = (float) (180 * Math.acos(2 * rand.nextFloat() - 1) / Math.PI);
		float yaw = (float) (2 * Math.PI * rand.nextFloat());
		Vec3 to = look.xRot(pitch).yRot(yaw).normalize().scale(rand.nextDouble(maxPotency * 5) < potency ? range : 0.5).add(position());
		ModuleEffectLightning.doLightning(rand.nextLong(100, 100000), level(), data.getCaster(level()), position(), to, range, potency, duration);
	}

	@Override
	protected void tickParticles(SpellRing spellRing, SpellData spellData) {
		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.enableMotionCalculation();
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.setColorFunction(new InterpColorHSV(spellRing.getPrimaryColor(), spellRing.getSecondaryColor()));
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position().add(getDeltaMovement())), 10, 0, (i, build) -> {
			build.setScaleFunction(new InterpScale((float) RandUtil.nextDouble(0.3, 0.8), 0));
			build.setLifetime(RandUtil.nextInt(30, 40));
			build.setMotion(new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01)));
			build.setAcceleration(new Vec3(0, RandUtil.nextDouble(0.0005, 0.003), 0));
		});
		glitter.disableMotionCalculation();
		glitter.setMotion(Vec3.ZERO);
		ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position()), 2, 0, (i, build) -> {
			build.setScaleFunction(new InterpScale(RandUtil.nextFloat(2f, 3), 0));
			build.setLifetime(RandUtil.nextInt(5, 10));
		});
	}

	@Override
	protected void goBoom(SpellRing spellRing, SpellData data) {
		SpellRing ring = getChild();
		if (ring.getModule() != null) {
			double range = ring.getAttributeValue(level(), AttributeRegistry.RANGE, data);
			double potency = ring.getAttributeValue(level(), AttributeRegistry.POTENCY, data);
			double duration = ring.getAttributeValue(level(), AttributeRegistry.DURATION, data);
			int step = Math.max(1, (int) ring.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).min >> 2);
			for (int i = 0; i < potency; i += step) {
				RandUtilSeed rand = new RandUtilSeed(RandUtil.nextLong(100, 100000));
				Vec3 to = PosUtils.vecFromRotations(rand.nextFloat(0, 180), rand.nextFloat(0, 360)).scale(range).add(position());
				ModuleEffectLightning.doLightning(rand.nextLong(100, 100000), level(), data.getCaster(level()), position(), to, range, potency, duration);
			}
		}
		super.goBoom(spellRing, data);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		childRing = compound.getCompound("child_ring");
		child = null;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.put("child_ring", childRing);
	}
}

package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.common.module.effects.vanish.VanishTracker;
import net.minecraft.world.entity.EntitySelector;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import javax.annotation.Nullable;
import java.awt.Color;

/** What spirit wights and spirit blights share: they drift through walls towards players and only magic hurts them. */
public abstract class EntitySpirit extends Monster {
	private final double speed;

	protected EntitySpirit(EntityType<? extends EntitySpirit> type, Level level, double speed) {
		super(type, level);
		this.speed = speed;
		xpReward = 5;
	}

	@Override
	public void tick() {
		super.tick();
		if (isNoAi() || isRemoved()) return;
		fallDistance = 0;

		Player target = getNearest(300);
		if (!level().isClientSide) {
			if (tickCount % RandUtil.nextInt(100, 200) == 0) playSound(ModSounds.HALLOWED_SPIRIT, RandUtil.nextFloat(), RandUtil.nextFloat());
			if (getTarget() != target) setTarget(target);
			tickServer();
		}
		if (target != null) {
			noPhysics = true;
			Vec3 direction = position().subtract(target.position()).normalize();
			setDeltaMovement(direction.scale(-speed));
			setYRot((float) (-Mth.atan2(direction.x, direction.z) * 180 / Math.PI - 180) / 2);
		} else {
			if (!verticalCollision) setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
			noPhysics = false;
		}

		double distance = target == null ? Double.MAX_VALUE : target.distanceToSqr(this);
		if (level().isClientSide) tickParticles(distance < 2 * 2, distance < 30 * 30);
		else if (distance < 2 * 2) {
			target.hurt(damageSources().magic(), 0.15f);
			target.invulnerableTime = 0;
		}
	}

	@Nullable
	private Player getNearest(double range) {
		return level().getNearestPlayer(getX(), getY(), getZ(), range, entity -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !VanishTracker.isVanished(entity));
	}

	protected void tickServer() {
	}

	protected abstract void tickParticles(boolean angry, boolean playerNear);

	protected abstract Color getParticleColor();

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !isMagic(source);
	}

	private static boolean isMagic(DamageSource source) {
		return source.is(Tags.DamageTypes.IS_MAGIC) || source.is(DamageTypeTags.WITCH_RESISTANT_TO);
	}

	@Override
	public void handleDamageEvent(DamageSource source) {
		super.handleDamageEvent(source);
		LibParticles.SPIRIT_WIGHT_HURT(level(), position());
	}

	@Override
	public void die(DamageSource cause) {
		if (level().isClientSide) {
			ParticleBuilder glitter = new ParticleBuilder(RandUtil.nextInt(100, 150));
			glitter.setColor(Color.WHITE);
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.setAlphaFunction(new InterpFloatInOut(0.1f, 0.1f));
			glitter.setAcceleration(Vec3.ZERO);
			ParticleSpawner.spawn(glitter, level(), new StaticInterp<>(position().add(0, getBbHeight(), 0)), 1000, 0, (i, build) -> {
				double radius = 0.2;
				build.setDeceleration(new Vec3(RandUtil.nextDouble(0.8, 0.95), RandUtil.nextDouble(0.8, 0.95), RandUtil.nextDouble(0.8, 0.95)));
				build.addMotion(new Vec3(RandUtil.nextDouble(-radius, radius), RandUtil.nextDouble(-radius, radius), RandUtil.nextDouble(-radius, radius)));
				build.setLifetime(RandUtil.nextInt(200, 250));
				build.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.6f, 1.5f), 0));
				build.setColor(RandUtil.nextBoolean() ? Color.WHITE : getParticleColor());
			});
		} else {
			playSound(ModSounds.BASS_BOOM, 3, 0.5f);
			playSound(ModSounds.BASS_BOOM, 1, RandUtil.nextFloat(1, 1.5f));
		}
		super.die(cause);
	}
}

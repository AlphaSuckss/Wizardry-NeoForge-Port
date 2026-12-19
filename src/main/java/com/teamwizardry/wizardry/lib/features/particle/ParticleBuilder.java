package com.teamwizardry.wizardry.lib.features.particle;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.particle.functions.RenderFunction;
import com.teamwizardry.wizardry.lib.features.particle.functions.RenderFunctionBasic;
import com.teamwizardry.wizardry.lib.features.particle.functions.TickFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

public class ParticleBuilder implements Cloneable {
	int lifetime;
	float animStart = 0;
	float animEnd = 1;
	RenderFunction renderFunc;
	InterpFunction<Color> colorFunc = new StaticInterp<>(Color.WHITE);
	InterpFunction<Float> alphaFunc = new StaticInterp<>(1f);
	InterpFunction<Float> scaleFunc = new StaticInterp<>(1f);
	InterpFunction<Float> rotationFunc = new StaticInterp<>(0f);
	boolean positionEnabled = false;
	InterpFunction<Vec3> positionFunc = new StaticInterp<>(Vec3.ZERO);
	EnumMovementMode movementMode = EnumMovementMode.IN_DIRECTION;
	boolean motionCalculation = false;
	Vec3 motion = Vec3.ZERO;
	Vec3 acceleration = new Vec3(0, -0.01, 0);
	Vec3 deceleration = new Vec3(0.95, 0.95, 0.95);
	Vec3 friction = new Vec3(0.9, 1, 0.9);
	TickFunction tickFunction;
	Vec3 positionOffset = Vec3.ZERO;
	boolean canCollide = false;
	boolean canBounce = false;
	double bounceMagnitude = 0.9;
	Vec3 jitterMagnitude = new Vec3(0.05, 0.05, 0.05);
	float jitterChance = 0;
	boolean defaultRandomizations = true;

	public ParticleBuilder(int lifetime) {
		this.lifetime = lifetime;
	}

	public ParticleBuilder setLifetime(int value) {
		lifetime = value;
		return this;
	}

	public ParticleBuilder setAnimStart(float value) {
		animStart = value;
		return this;
	}

	public ParticleBuilder setAnimEnd(float value) {
		animEnd = value;
		return this;
	}

	public ParticleBuilder setRenderFunction(RenderFunction value) {
		renderFunc = value;
		return this;
	}

	public ParticleBuilder setRender(ResourceLocation value) {
		renderFunc = new RenderFunctionBasic(value, false);
		return this;
	}

	public ParticleBuilder setRenderNormalLayer(ResourceLocation value) {
		renderFunc = new RenderFunctionBasic(value, true);
		return this;
	}

	public ParticleBuilder setColorFunction(InterpFunction<Color> value) {
		colorFunc = value;
		return this;
	}

	public ParticleBuilder setColor(Color value) {
		colorFunc = new StaticInterp<>(value);
		return this;
	}

	public ParticleBuilder setAlphaFunction(InterpFunction<Float> value) {
		alphaFunc = value;
		return this;
	}

	public ParticleBuilder setAlpha(float value) {
		alphaFunc = new StaticInterp<>(value);
		return this;
	}

	public ParticleBuilder setScaleFunction(InterpFunction<Float> value) {
		scaleFunc = value;
		return this;
	}

	public ParticleBuilder setScale(float value) {
		scaleFunc = new StaticInterp<>(value);
		return this;
	}

	public ParticleBuilder setRotation(float value) {
		rotationFunc = new StaticInterp<>(value);
		return this;
	}

	public ParticleBuilder setRotation(InterpFunction<Float> value) {
		rotationFunc = value;
		return this;
	}

	public ParticleBuilder setPositionFunction(InterpFunction<Vec3> value) {
		positionEnabled = true;
		positionFunc = value;
		return this;
	}

	public ParticleBuilder disablePosition() {
		positionEnabled = false;
		return this;
	}

	public ParticleBuilder enablePosition() {
		positionEnabled = true;
		return this;
	}

	public ParticleBuilder setMovementMode(EnumMovementMode value) {
		movementMode = value;
		return this;
	}

	public ParticleBuilder setMotion(Vec3 value) {
		motion = value;
		return this;
	}

	public ParticleBuilder addMotion(Vec3 value) {
		motion = motion.add(value);
		return this;
	}

	public ParticleBuilder setCollision(boolean value) {
		canCollide = value;
		return this;
	}

	public ParticleBuilder setAcceleration(Vec3 value) {
		acceleration = value;
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder addAcceleration(Vec3 value) {
		acceleration = acceleration.add(value);
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder setDeceleration(Vec3 value) {
		deceleration = value;
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder addDeceleration(Vec3 value) {
		deceleration = deceleration.add(value);
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder setFriction(Vec3 value) {
		friction = value;
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder addFriction(Vec3 value) {
		friction = friction.add(value);
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder setTick(TickFunction value) {
		tickFunction = value;
		return this;
	}

	public ParticleBuilder enableMotionCalculation() {
		motionCalculation = true;
		return this;
	}

	public ParticleBuilder disableMotionCalculation() {
		motionCalculation = false;
		return this;
	}

	public ParticleBuilder setPositionOffset(Vec3 value) {
		positionOffset = value;
		return this;
	}

	public Vec3 getPositionOffset() {
		return positionOffset;
	}

	public ParticleBuilder addPositionOffset(Vec3 value) {
		positionOffset = positionOffset.add(value);
		return this;
	}

	public ParticleBuilder setJitter(int chance, Vec3 value) {
		jitterMagnitude = value;
		jitterChance = 1f / chance;
		return this;
	}

	public ParticleBuilder enableRandom() {
		defaultRandomizations = true;
		return this;
	}

	public ParticleBuilder disableRandom() {
		defaultRandomizations = false;
		return this;
	}

	public void setCanBounce(boolean value) {
		canBounce = value;
	}

	public void setBounceMagnitude(double value) {
		bounceMagnitude = value;
	}

	private static double rand(double range) {
		return (ThreadLocalRandom.current().nextDouble() - 0.5) * range;
	}

	@Nullable
	public ParticleBase build(Level world, Vec3 pos) {
		if (renderFunc == null) return null;
		ParticleBuilder settings = clone();
		Vec3 start = pos.add(positionOffset);
		if (defaultRandomizations) {
			start = start.add(rand(0.1), rand(0.1), rand(0.1));
			settings.motion = motion.add(rand(0.01), rand(0.01), rand(0.01));
			settings.lifetime += (int) rand(lifetime * 0.1);
			settings.animStart += (float) rand(0.05);
			settings.animEnd += (float) rand(0.05);
		}
		return new ParticleBase(world, start, settings);
	}

	@Override
	public ParticleBuilder clone() {
		try {
			return (ParticleBuilder) super.clone();
		} catch (CloneNotSupportedException e) {
			throw new AssertionError(e);
		}
	}
}

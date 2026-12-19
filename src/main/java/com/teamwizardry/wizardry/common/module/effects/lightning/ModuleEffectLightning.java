package com.teamwizardry.wizardry.common.module.effects.lightning;

import com.teamwizardry.wizardry.api.LightningGenerator;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextSuper;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleOverrideSuper;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.common.core.LightningTracker;
import com.teamwizardry.wizardry.common.entity.projectile.EntityLightningProjectile;
import com.teamwizardry.wizardry.common.network.PacketRenderLightningBolt;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashSet;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.LOOK;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "effect_lightning")
public class ModuleEffectLightning implements IModuleEffect {

	@Override
	public void initEffect(ModuleInstanceEffect instance) {
	}

	@ModuleOverride("shape_touch_render")
	public boolean onRenderTouch(Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		return true;
	}

	@ModuleOverride("shape_projectile_render")
	public boolean onRenderProjectile(Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		return true;
	}

	@ModuleOverride("shape_cone_render")
	public boolean onRenderCone(Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		return true;
	}

	@ModuleOverride("shape_beam_render")
	public boolean onRenderBeam(Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		return true;
	}


	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_range", "modifier_increase_potency", "modifier_extend_time"};
	}

	public static void doLightning(long seed, Level world, Entity caster, Vec3 from, Vec3 to, double offshootRange, double potency, double duration) {
		RandUtilSeed rand = new RandUtilSeed(seed);
		ArrayList<Vec3> points = new ArrayList<>();
		LightningGenerator.generate(rand, from, to, offshootRange).forEach(points::add);

		world.playSound(null, BlockPos.containing(to), ModSounds.LIGHTNING, SoundSource.NEUTRAL, 0.1f, RandUtil.nextFloat(1, 1.5f));
		world.playSound(null, BlockPos.containing(from), ModSounds.LIGHTNING, SoundSource.NEUTRAL, 0.1f, RandUtil.nextFloat(1, 1.5f));

		HashSet<BlockPos> positions = new HashSet<>();
		for (Vec3 point : points)
			positions.add(BlockPos.containing(point));

		HashSet<LivingEntity> entities = new HashSet<>();
		AABB all = new AABB(from, to);
		for (Vec3 point : points) all = all.minmax(new AABB(point, point));
		for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class, all.inflate(1)))
			for (BlockPos position : BlockPos.betweenClosed(BlockPos.containing(entity.getBoundingBox().getMinPosition()), BlockPos.containing(entity.getBoundingBox().getMaxPosition())))
				if (positions.contains(position) && entity.getBoundingBox().intersects(new AABB(position).contract(0.2, 0.2, 0.2))) {
					entities.add(entity);
					break;
				}
		if (caster != null) entities.remove(caster);

		for (Entity entity : entities)
			LightningTracker.INSTANCE.addEntity(from, entity, caster, potency, duration);

		doLightningRender(seed, world, from, to, offshootRange);
	}

	public static void doLightningRender(long seed, Level world, Vec3 from, Vec3 to, double offshootRange) {
		PacketHandler.NETWORK.sendToAllAround(new PacketRenderLightningBolt(seed, from, to, offshootRange),
				new NetworkRegistry.TargetPoint(world, from.x, from.y, from.z, 256));
	}

	@ModuleOverride("shape_self_run")
	public void onRunSelf(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		if (world.isClientSide) return;

		Entity caster = data.getCaster(world);
		if (caster == null) return;
		Vec3 origin = data.getOrigin(world);
		if (origin == null) return;

		if (!childRing.taxCaster(world, data, true)) return;

		double range = childRing.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double potency = childRing.getAttributeValue(world, AttributeRegistry.POTENCY, data);
		double duration = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data);

		RandUtilSeed rand = new RandUtilSeed(RandUtil.nextLong(100, 100000));
		float pitch = rand.nextFloat(-45, 45);
		float yaw = rand.nextFloat(0, 360);
		doLightning(rand.nextLong(100, 100000), world, caster, origin, Vec3.directionFromRotation(pitch, yaw).normalize().scale(range).add(origin), range, potency, duration);
	}

	@ModuleOverride("shape_touch_run")
	public void onRunTouch(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		Vec3 look = data.getData(LOOK);
		Entity caster = data.getCaster(world);
		Vec3 origin = data.getOriginWithFallback(world);
		if (look == null || caster == null || origin == null) return;

		if (!childRing.taxCaster(world, data, true)) return;

		double range = childRing.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double potency = childRing.getAttributeValue(world, AttributeRegistry.POTENCY, data);
		double duration = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data);

		HitResult trace = new RayTrace(world, look, origin,
				RayTrace.reach(caster))
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		doLightning(RandUtil.nextLong(100, 100000), world, caster, origin, trace.getLocation(), range, potency, duration);
	}

	@ModuleOverride("shape_projectile_run")
	public boolean onRunProjectile(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		if (world.isClientSide) return true;

		Vec3 origin = data.getOriginWithFallback(world);
		if (origin == null) return true;

		if (!childRing.taxCaster(world, data, true)) return true;

		double dist = shape.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double speed = shape.getAttributeValue(world, AttributeRegistry.SPEED, data);

		EntityLightningProjectile proj = new EntityLightningProjectile(world, shape, childRing, data, (float) dist, (float) speed, (float) 0.1);
		proj.setPos(origin.x, origin.y, origin.z);
		world.addFreshEntity(proj);

		return true;
	}

	@ModuleOverride("shape_beam_run")
	public void onRunBeam(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		if (world.isClientSide) return;
		Entity caster = data.getCaster(world);
		float yaw = data.getYaw();
		float pitch = data.getPitch();
		Vec3 origin = data.getOriginHand(world);

		if (origin == null) return;

		if (!childRing.taxCaster(world, data, true)) return;

		double lightningRange = childRing.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double lightningPotency = childRing.getAttributeValue(world, AttributeRegistry.POTENCY, data);
		double lightningDuration = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data);
		double beamRange = shape.getAttributeValue(world, AttributeRegistry.RANGE, data);

		HitResult traceResult = new RayTrace(world, PosUtils.vecFromRotations(pitch, yaw), origin, beamRange)
				.setSkipBlocks(true)
				.setSkipEntities(true)
				.trace();

		doLightning(RandUtil.nextLong(100, 100000), world, caster, origin, traceResult.getLocation(), lightningRange, lightningPotency, lightningDuration);
	}

	@ModuleOverride("generic_chargeup_time")
	public int modifyChargeupTime(int originalTime, @ContextRing SpellRing mySpellRing) {
		return mySpellRing.getChargeUpTime();
	}

	@ModuleOverride("shape_cone_run")
	public void onRunCone(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		float yaw = data.getYaw();
		float pitch = data.getPitch();
		Vec3 origin = data.getOriginHand(world);
		Entity caster = data.getCaster(world);

		if (origin == null) return;

		if (!childRing.taxCaster(world, data, true)) return;

		double coneRange = shape.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double lightningRange = childRing.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double lightningPotency = childRing.getAttributeValue(world, AttributeRegistry.POTENCY, data);
		double lightningDuration = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data);

		RandUtilSeed rand = new RandUtilSeed(RandUtil.nextLong(100, 100000));

		float angle = (float) coneRange * 2;
		float newPitch = pitch + rand.nextFloat(-angle, angle);
		float newYaw = yaw + rand.nextFloat(-angle, angle);

		Vec3 to = Vec3.directionFromRotation(newPitch, newYaw).normalize().scale(coneRange).add(origin);
		doLightning(rand.nextLong(100, 100000), world, caster, origin, to, lightningRange, lightningPotency, lightningDuration);
	}

	@ModuleOverride("shape_zone_run")
	public boolean onRunZone(@ContextSuper ModuleOverrideSuper ovdSuper, Level world, SpellData data, SpellRing shape, @ContextRing SpellRing childRing) {
		if (ovdSuper.hasSuper())
			ovdSuper.invoke(true, world, data, shape);


		Entity caster = data.getCaster(world);
		Vec3 targetPos = data.getTargetWithFallback(world);

		if (targetPos == null) return true;

		if (!childRing.taxCaster(world, data, true)) return true;

		double lightningRange = childRing.getAttributeValue(world, AttributeRegistry.RANGE, data);
		double lightningPotency = childRing.getAttributeValue(world, AttributeRegistry.POTENCY, data);
		double lightningDuration = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data);
		double zoneAoE = shape.getAttributeValue(world, AttributeRegistry.AREA, data);
		double zoneRange = shape.getAttributeValue(world, AttributeRegistry.RANGE, data);

		Vec3 min = targetPos.subtract(zoneAoE / 2, zoneRange / 2, zoneAoE / 2);
		Vec3 max = targetPos.add(zoneAoE / 2, zoneRange / 2, zoneAoE / 2);

		RandUtilSeed rand = new RandUtilSeed(RandUtil.nextLong(100, 100000));

		Vec3 from = new Vec3(rand.nextDouble(min.x, max.x), rand.nextDouble(min.y, max.y), rand.nextDouble(min.z, max.z));
		float pitch = (float) (180 * Math.asin(2 * rand.nextDouble() - 1) / Math.PI);
		float yaw = (float) rand.nextDouble(360);

		Vec3 to = Vec3.directionFromRotation(pitch, yaw).normalize().scale(lightningRange).add(from);

		doLightning(rand.nextLong(100, 100000), world, caster, from, to, lightningRange, lightningPotency, lightningDuration);
		return true;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, @ContextRing SpellRing spellRing) {
		// NO-OP, should always be overriding a shape
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, @ContextRing SpellRing spellRing) {
		// NO-OP, should always be overriding a shape
	}
}

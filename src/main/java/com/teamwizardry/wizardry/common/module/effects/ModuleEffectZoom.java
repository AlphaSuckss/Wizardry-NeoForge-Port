package com.teamwizardry.wizardry.common.module.effects;

import javax.annotation.Nullable;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpLine;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellData.DataField;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.LOOK;
import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.ORIGIN;
import static com.teamwizardry.wizardry.api.spell.SpellData.constructField;

/**
 * Created by Demoniaque.
 */
// TODO: Tracer's blink sound effect
@RegisterModule(ID="effect_zoom")
public class ModuleEffectZoom implements IModuleEffect {

	private static final DataField<Vec3> ORIGINAL_LOC = constructField("original_loc", Vec3.class);

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_range"};
	}

	/** Goes back along the way until the entity fits, so that nobody ends up in a wall. */
	@Nullable
	private static Vec3 findRoom(Level world, Entity entity, Vec3 hit, Vec3 look, double distance) {
		Vec3 back = look.normalize().scale(-0.25);
		for (int i = 0; i * 0.25 <= distance; i++) {
			Vec3 feet = hit.add(back.scale(i));
			if (world.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(feet))) return feet;
			Vec3 below = feet.subtract(0, entity.getBbHeight(), 0);
			if (look.y > 0 && world.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(below))) return below;
		}
		return null;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity entityHit = spell.getVictim(world);
		Vec3 look = spell.getData(LOOK);
		Vec3 origin = spell.getData(ORIGIN);

		if (entityHit == null) return true;
		else {
			if (!spellRing.taxCaster(world, spell, true)) return false;

			if (look == null) return true;
			if (origin == null) return true;

			double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);
			HitResult trace = new RayTrace(world, look, origin, range)
					.setEntityFilter(input -> input != entityHit)
					.setIgnoreBlocksWithoutBoundingBoxes(true)
					.setReturnLastUncollidableBlock(false)
					.trace();

			spell.addData(ORIGINAL_LOC, entityHit.position());

			Vec3 target = findRoom(world, entityHit, trace.getLocation(), look, origin.distanceTo(trace.getLocation()));
			if (target == null) return true;
			entityHit.teleportTo(target.x, target.y, target.z);

			entityHit.setDeltaMovement(0, entityHit.getDeltaMovement().y, entityHit.getDeltaMovement().z);
			entityHit.setDeltaMovement(entityHit.getDeltaMovement().x, 0, entityHit.getDeltaMovement().z);
			entityHit.setDeltaMovement(entityHit.getDeltaMovement().x, entityHit.getDeltaMovement().y, 0);
			entityHit.hurtMarked = true;
		}
		if (entityHit instanceof LivingEntity) {
			((LivingEntity) entityHit).addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 2, 1, true, false));
			((LivingEntity) entityHit).addEffect(new MobEffectInstance(ModPotions.NULL_MOVEMENT, 2, 1, true, false));
		}

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {

		Entity entity = spell.getVictim(world);
		if (entity == null) return;

		Vec3 origin = spell.getData(ORIGINAL_LOC);
		if (origin == null) return;

		Vec3 to = entity.position();

		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setAlphaFunction(new InterpFloatInOut(0.0f, 0.3f));

		glitter.enableMotionCalculation();
		glitter.disableRandom();
		glitter.setCollision(true);
		glitter.setTick(particle -> {
			if (particle.getAge() >= particle.getLifetime() / RandUtil.nextDouble(2, 5)) {
				if (particle.getAcceleration().y == 0)
					particle.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.05, -0.01), 0));
			} else if (particle.getAcceleration().x != 0 || particle.getAcceleration().y != 0 || particle.getAcceleration().z != 0) {
				particle.setAcceleration(Vec3.ZERO);
			}
		});
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(origin.add(0, entity.getBbHeight() / 2.0, 0)), 10, 0, (aFloat, particleBuilder) -> {
			glitter.setPositionOffset(new Vec3(
					RandUtil.nextDouble(-0.5, 0.5),
					RandUtil.nextDouble(-0.5, 0.5),
					RandUtil.nextDouble(-0.5, 0.5)
			));
			ParticleSpawner.spawn(glitter, world, new InterpLine(origin.add(particleBuilder.getPositionOffset()), to.add(particleBuilder.getPositionOffset()).add(0, entity.getBbHeight() / 2.0, 0)), (int) origin.distanceTo(to) * 5, 0, (aFloat2, particleBuilder2) -> {
				glitter.setAlpha(RandUtil.nextFloat(0.5f, 0.8f));
				glitter.setScale(RandUtil.nextFloat(0.3f, 0.6f));
				glitter.setLifetime(RandUtil.nextInt(30, 50));
				glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
				glitter.setAlphaFunction(new InterpFloatInOut(0f, 1f));
			});
		});
	}
}

package com.teamwizardry.wizardry.common.module.shapes;

import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpCircle;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceShape;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Random;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.*;


/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "shape_zone")
public class ModuleShapeZone implements IModuleShape, ILingeringModule {

	private static final String ZONE_TICK = "zone_tick";

	private static final Random randy = new Random();

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_increase_potency", "modifier_extend_range", "modifier_extend_time"};
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean ignoreResultsForRendering() {
		return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean shouldRunChildren() {
		return false;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean run(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		//		Vec3 position = spell.getData(ORIGIN);
//		Entity caster = spell.getCaster(world);
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		boolean overriden = overrides.onRunZone(world, spell, spellRing);
		if (overriden) return true;

		Vec3 targetPos = spell.getTarget(world);

		if (targetPos == null) return false;

		double maxPotency = spellRing.getModule() != null ? spellRing.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).max : 1;
		double minPotency = spellRing.getModule() != null ? spellRing.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).min : 1;

		double aoe = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);
		double potency = Math.max(minPotency, spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell));
		double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);

		Vec3 min = targetPos.subtract(aoe, range, aoe);
		Vec3 max = targetPos.add(aoe, range, aoe);

		CompoundTag info = spell.getDataWithFallback(SpellData.DefaultKeys.COMPOUND, new CompoundTag());

		// Fires at once, and then after every delay. The delay does not have to be a whole number.
		double delay = maxPotency - potency;
		double zoneTick = NBTHelper.hasKey(info, ZONE_TICK) ? NBTHelper.getDouble(info, ZONE_TICK, 0) - 1 : 0;
		boolean fires = zoneTick <= 0;
		NBTHelper.setDouble(info, ZONE_TICK, !fires ? zoneTick : delay > 0 ? delay + 1 : 0);
		spell.addData(COMPOUND, info);

		if (fires) {
			if (!spellRing.taxCaster(world, spell, true)) return false;

			BlockPos target = BlockPos.containing(RandUtil.nextDouble(min.x, max.x), RandUtil.nextDouble(min.y, max.y), RandUtil.nextDouble(min.z, max.z));
			List<Entity> entities = world.getEntitiesOfClass(Entity.class, new AABB(min.x, min.y, min.z, max.x, max.y, max.z));

			boolean hasCaster = spell.getCaster(world) != null;
			for (Entity entity : entities) {
				if (!hasCaster) break;
				if (entity.isSpectator()) continue;
				if(potency == 0 && randy.nextInt(2) == 0) continue;
				else if(randy.nextInt(((int)potency)+1) > 0) continue;

				Vec3 vec = new Vec3(RandUtil.nextDouble(min.x, max.x), RandUtil.nextDouble(min.y, max.y), RandUtil.nextDouble(min.z, max.z));

				SpellData copy = spell.copy();
				copy.processEntity(entity, false);
				copy.addData(YAW, entity.getYRot());
				copy.addData(PITCH, entity.getXRot());
				copy.addData(ORIGIN, vec);

				if (spellRing.getChildRing() != null)
					spellRing.getChildRing().runSpellRing(world, copy, true);
			}

			Vec3 pos = Vec3.atLowerCornerOf(target).add(0.5, 0.5, 0.5);
			if (pos.distanceToSqr(targetPos) > aoe * aoe) return true;

			SpellData copy = spell.copy();
			copy.addData(ORIGIN, pos);
			copy.processBlock(target, Direction.UP, pos);
			copy.addData(YAW, RandUtil.nextFloat(-180, 180));
			copy.addData(PITCH, RandUtil.nextFloat(-50, 50));

			if (spellRing.getChildRing() != null)
				spellRing.getChildRing().runSpellRing(world, copy, true);
		}

		return true;
	}

	@OnlyIn(Dist.CLIENT)
	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceShape instance, SpellData data, SpellRing ring, float partialTicks) {
		Vec3 look = data.getData(SpellData.DefaultKeys.LOOK);
		Entity caster = data.getCaster(world);

		if (caster == null) return data;
		if (look == null) return data;

		Vec3 target;

		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		HitResult result = new RayTrace(world, look, new Vec3(interpPosX, interpPosY + caster.getEyeHeight(), interpPosZ),
				RayTrace.reach(caster))
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		data.processTrace(result);

		BlockPos pos = data.getTargetPos();
		if (pos == null) return data;

		data.processTrace(result);

		target = data.getTarget(world);

		if (target == null) return data;

		double aoe = ring.getAttributeValue(world, AttributeRegistry.AREA, data);

		RenderUtils.drawCircle(target, aoe, false, false);

		return data;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderZone(world, spell, spellRing)) return;

		Vec3 target = spell.getTarget(world);

		if (target == null) return;
		if (RandUtil.nextInt(10) != 0) return;

		double aoe = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);

		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setScaleFunction(new InterpScale(1, 0));
		glitter.setCollision(true);
		ParticleSpawner.spawn(glitter, world, new InterpCircle(target, new Vec3(0, 1, 0), (float) aoe, 1, RandUtil.nextFloat()), (int) (aoe * 25), 10, (aFloat, particleBuilder) -> {
			glitter.setAlphaFunction(new InterpFloatInOut(0.3f, 0.3f));
			glitter.setLifetime(RandUtil.nextInt(30, 50));
			glitter.setColorFunction(new InterpColorHSV(spellRing.getPrimaryColor(), spellRing.getSecondaryColor()));
			glitter.setMotion(new Vec3(
					RandUtil.nextDouble(-0.01, 0.01),
					RandUtil.nextDouble(-0.1, 0.1),
					RandUtil.nextDouble(-0.01, 0.01)
			));
		});
	}

	@Override
	public int getLingeringTime(Level world, SpellData spell, SpellRing spellRing) {
		return (int) spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;
	}

	////////////////

	@ModuleOverride("shape_zone_run")
	public boolean onRunZone(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}

	@ModuleOverride("shape_zone_render")
	public boolean onRenderZone(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}
}

package com.teamwizardry.wizardry.common.module.shapes;

import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpLine;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceShape;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.*;


/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="shape_cone")
public class ModuleShapeCone implements IModuleShape {

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency", "modifier_extend_range"};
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
		float yaw = spell.getYaw();
		float pitch = spell.getPitch();
		Entity caster = spell.getCaster(world);

		Vec3 origin = spell.getOriginHand(world);
		if (origin == null) return false;

		double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);
		int potency = (int) (spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell));

		for (int i = 0; i < potency; i++) {

			if (!spellRing.taxCaster(world, spell, 1.0 / potency, true)) return false;
			
			long seed = RandUtil.nextLong(100, 10000);
			spell.addData(SEED, seed);
			
			IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
			overrides.onRunCone(world, spell, spellRing);
			
			float angle = (float) range * 2;
			float newPitch = pitch + RandUtil.nextFloat(-angle, angle);
			float newYaw = yaw + RandUtil.nextFloat(-angle, angle);

			Vec3 target = PosUtils.vecFromRotations(newPitch, newYaw);

			SpellData newSpell = spell.copy();

			HitResult result = new RayTrace(world, target.normalize(), origin, range)
					.setEntityFilter(input -> input != caster)
					.trace();

			Vec3 lookFallback = spell.getData(LOOK);
			if (lookFallback != null) lookFallback = origin.add(lookFallback.scale(range));
			newSpell.processTrace(result, lookFallback);

			// One for each ray. What runSpellRing sends afterwards has no target.
			instance.sendRenderPacket(world, newSpell, spellRing);

			newSpell.addData(ORIGIN, result.getLocation());

			if (spellRing.getChildRing() != null) {
				spellRing.getChildRing().runSpellRing(world, newSpell, true);
			}
		}

		return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderCone(world, spell, spellRing)) return;

		Vec3 target = spell.getTarget(world);

		if (target == null) return;

		Vec3 origin = spell.getOriginHand(world);
		if (origin == null) return;

		ParticleBuilder lines = new ParticleBuilder(10);
		lines.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		lines.setScaleFunction(new InterpScale(0.5f, 0));
		lines.setColorFunction(new InterpColorHSV(spellRing.getPrimaryColor(), spellRing.getSecondaryColor()));
		ParticleSpawner.spawn(lines, world, new InterpLine(origin, target), (int) target.distanceTo(origin) * 4, 0, (aFloat, particleBuilder) -> {
			lines.setAlphaFunction(new InterpFloatInOut(0.3f, 0.3f));
			lines.setLifetime(RandUtil.nextInt(10, 20));
		});
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceShape instance, SpellData data, SpellRing ring, float partialTicks) {
		Vec3 look = data.getData(LOOK);

		Entity caster = data.getCaster(world);
		Vec3 origin = data.getOrigin(world);
		Vec3 target;

		if (look == null) return data;
		if (caster == null) return data;
		if (origin == null) return data;

		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		double dist = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		HitResult result = new RayTrace(
				world, look, new Vec3(interpPosX, interpPosY + caster.getEyeHeight(), interpPosZ), dist)
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		data.processTrace(result);

		target = data.getTarget(world);
		if (target == null) return data;

		RenderUtils.drawCircle(target, dist / 4.0, true, true);

		return data;
	}

	/////////////
	
	@ModuleOverride("shape_cone_run")
	public void onRunCone(Level world, SpellData data, SpellRing shape) {
		// Default implementation
	}
	
	@ModuleOverride("shape_cone_render")
	public boolean onRenderCone(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}
}

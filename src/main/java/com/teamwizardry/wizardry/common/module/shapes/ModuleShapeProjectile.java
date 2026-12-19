package com.teamwizardry.wizardry.common.module.shapes;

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
import com.teamwizardry.wizardry.common.entity.projectile.EntitySpellProjectile;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.LOOK;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="shape_projectile")
public class ModuleShapeProjectile implements IModuleShape {

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_range", "modifier_increase_speed"};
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
		if (world.isClientSide) return true;

		Vec3 origin = spell.getOriginWithFallback(world);
		if (origin == null) return false;

		double dist = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);
		double speed = spellRing.getAttributeValue(world, AttributeRegistry.SPEED, spell);

		if (!spellRing.taxCaster(world, spell, true)) return false;
		
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);

		EntitySpellProjectile proj = new EntitySpellProjectile(world, spellRing, spell, (float) dist, (float) speed, (float) 0.1, !overrides.onRunProjectile(world, spell, spellRing));
		proj.setPos(origin.x, origin.y, origin.z);
		proj.hurtMarked = true;

		boolean success = world.addFreshEntity(proj);
		if (success)
			world.playSound(null, BlockPos.containing(origin), ModSounds.PROJECTILE_LAUNCH, SoundSource.PLAYERS, 1f, (float) RandUtil.nextDouble(1, 1.5));
		return success;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		overrides.onRenderProjectile(world, spell, spellRing);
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

		double dist = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		HitResult result = new RayTrace(
				world, look, new Vec3(interpPosX, interpPosY + caster.getEyeHeight(), interpPosZ), dist)
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		data.processTrace(result);

		target = data.getTarget(world);
		if (target == null) return data;
		RenderUtils.drawCircle(target, 0.3, true, false);

		return data;
	}
	
	///////////
	
	@ModuleOverride("shape_projectile_run")
	public boolean onRunProjectile(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;		
	}

	
	@ModuleOverride("shape_projectile_render")
	public boolean onRenderProjectile(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}
}

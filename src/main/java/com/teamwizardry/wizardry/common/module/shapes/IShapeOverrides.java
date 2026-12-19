package com.teamwizardry.wizardry.common.module.shapes;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverrideInterface;
import net.minecraft.world.level.Level;

public interface IShapeOverrides {
	
	@ModuleOverrideInterface("shape_touch_render")
	boolean onRenderTouch(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_projectile_render")
	boolean onRenderProjectile(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_cone_render")
	boolean onRenderCone(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_beam_render")
	boolean onRenderBeam(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_zone_render")
	boolean onRenderZone(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_self_render")
	boolean onRenderSelf(Level world, SpellData data, SpellRing shape);
	
	@ModuleOverrideInterface("shape_self_run")
	void onRunSelf(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_touch_run")
	void onRunTouch(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_projectile_run")
	boolean onRunProjectile(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_beam_run")
	void onRunBeam(Level world, SpellData data, SpellRing shape);

	@ModuleOverrideInterface("shape_cone_run")
	void onRunCone(Level world, SpellData data, SpellRing shape);

	/**
	 * @return Return true to prevent the original run method from executing after this runs.
	 */
	@ModuleOverrideInterface("shape_zone_run")
	boolean onRunZone(Level world, SpellData data, SpellRing shape);
}

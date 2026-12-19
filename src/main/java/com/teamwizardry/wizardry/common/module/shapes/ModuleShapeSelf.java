package com.teamwizardry.wizardry.common.module.shapes;

import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.module.IModuleShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceShape;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "shape_self")
public class ModuleShapeSelf implements IModuleShape {

	@Override
	public boolean run(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		Entity caster = spell.getCaster(world);
		if (caster == null) return false;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		overrides.onRunSelf(world, spell, spellRing);

		spell.processEntity(caster, false);

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderSelf(world, spell, spellRing)) return;

		Entity caster = spell.getCaster(world);

		if (caster == null) return;

		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setAlphaFunction(new InterpFloatInOut(0.3f, 0.3f));
		glitter.enableMotionCalculation();
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(caster.position()), 50, 5, (i, build) -> {
			double radius = 1;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			build.setPositionOffset(new Vec3(
					RandUtil.nextDouble(-0.5, 0.5),
					RandUtil.nextDouble(-0.5, 0.5),
					RandUtil.nextDouble(-0.5, 0.5)
			));
			build.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.2f, 1f), 0f));
			build.setMotion(new Vec3(x, RandUtil.nextDouble(radius / 2.0, radius), z).normalize().scale(RandUtil.nextFloat()));
			build.setAcceleration(Vec3.ZERO);
			build.setLifetime(50);
			build.setDeceleration(new Vec3(0.8, 0.8, 0.8));

			if (RandUtil.nextBoolean()) {
				build.setColorFunction(new InterpColorHSV(spellRing.getPrimaryColor(), spellRing.getSecondaryColor()));
			} else {
				build.setColorFunction(new InterpColorHSV(spellRing.getSecondaryColor(), spellRing.getPrimaryColor()));
			}
		});

	}

	@OnlyIn(Dist.CLIENT)
	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceShape instance, SpellData data, SpellRing ring, float partialTicks) {
		Vec3 target = data.getTarget(world);
		Entity caster = data.getCaster(world);

		if (caster == null) return data;
		if (target == null) {
			target = caster.position();
			data.addData(SpellData.DefaultKeys.TARGET_HIT, target);
			data.addData(SpellData.DefaultKeys.TARGET_HIT, target);
		}
		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		RenderUtils.drawCircle(new Vec3(interpPosX, interpPosY + caster.getBbHeight() / 2.0, interpPosZ), 0.55, false, true);
		RenderUtils.drawCircle(new Vec3(interpPosX, interpPosY + caster.getBbHeight() / 2.0, interpPosZ), 0.6, false, true);

		return data;
	}

	///////////////////

	@ModuleOverride("shape_self_run")
	public void onRunSelf(Level world, SpellData data, SpellRing shape) {
		// Default implementation
	}

	@ModuleOverride("shape_self_render")
	public boolean onRenderSelf(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}
}

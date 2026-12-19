package com.teamwizardry.wizardry.common.module.shapes;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpCircle;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.module.IModuleShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceShape;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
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
@RegisterModule(ID = "shape_touch")
public class ModuleShapeTouch implements IModuleShape {

	@Override
	public boolean run(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		Vec3 look = spell.getData(LOOK);

		Entity caster = spell.getCaster(world);
		Vec3 origin = spell.getOrigin(world);

		if (look == null) return false;
		if (caster == null) return false;
		if (origin == null) return false;
		if (!spellRing.taxCaster(world, spell, true)) return false;

		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		overrides.onRunTouch(world, spell, spellRing);

		HitResult result = new RayTrace(
				world, look, origin,
				RayTrace.reach(caster))
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(false)
				.trace();

		spell.processTrace(result);
		return true;
	}

	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceShape instance, SpellData data, SpellRing ring, float partialTicks) {
		Vec3 look = data.getData(LOOK);

		Entity caster = data.getCaster(world);
		Vec3 origin = data.getOrigin(world);

		if (look == null) return data;
		if (caster == null) return data;
		if (origin == null) return data;

		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		HitResult result = new RayTrace(world, look, new Vec3(interpPosX, interpPosY + caster.getEyeHeight(), interpPosZ),
				RayTrace.reach(caster))
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(false)
				.trace();

		data.processTrace(result);

		BlockPos pos = data.getTargetPos();
		Direction facing = data.getFaceHit();
		Vec3 target = data.getTarget(world);
		if (pos == null) return data;

//		Direction facing = result.sideHit;
//		BlockState state = getCachableBlockstate(world, result.getBlockPos(), data);

		if (facing != null && !world.isEmptyBlock(pos))
			RenderUtils.drawFaceOutline(pos, facing);
		else if (target != null) {
			RenderUtils.drawCircle(target, 0.3, true, false);
		}

		data.processTrace(result);

		return data;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderTouch(world, spell, spellRing)) return;

		Entity targetEntity = spell.getVictim(world);

		if (targetEntity == null) return;

		ParticleBuilder glitter = new ParticleBuilder(1);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		ParticleSpawner.spawn(glitter, world, new InterpCircle(targetEntity.position().add(0, targetEntity.getBbHeight() / 2.0, 0), new Vec3(0, 1, 0), 1, 10), 50, RandUtil.nextInt(10, 15), (aFloat, particleBuilder) -> {
			if (RandUtil.nextBoolean()) {
				glitter.setColor(spellRing.getPrimaryColor());
				glitter.setMotion(new Vec3(0, RandUtil.nextDouble(0.01, 0.1), 0));
			} else {
				glitter.setColor(spellRing.getSecondaryColor());
				glitter.setMotion(new Vec3(0, RandUtil.nextDouble(-0.1, -0.01), 0));
			}
			glitter.setLifetime(RandUtil.nextInt(20, 30));
			glitter.setScale((float) RandUtil.nextDouble(0.3, 1));
			glitter.setAlphaFunction(new InterpFloatInOut(0.3f, (float) RandUtil.nextDouble(0.6, 1)));
			glitter.setLifetime(RandUtil.nextInt(10, 20));
			glitter.setScaleFunction(new InterpScale(1, 0));
		});
	}

	//////////////////

	@ModuleOverride("shape_touch_run")
	public void onRunTouch(Level world, SpellData data, SpellRing shape) {
		// Default implementation
	}

	@ModuleOverride("shape_touch_render")
	public boolean onRenderTouch(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}

}

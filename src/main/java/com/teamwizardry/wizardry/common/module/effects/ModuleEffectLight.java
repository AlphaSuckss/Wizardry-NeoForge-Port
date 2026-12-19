package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.common.tile.TileLight;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_light")
public class ModuleEffectLight implements IModuleEffect {

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		BlockPos targetPos = spell.getTargetPos();
		Direction facing = spell.getFaceHit();
		Entity caster = spell.getCaster(world);

		if (targetPos == null) return true;
		BlockPos finalPos = targetPos;
		if (facing != null && world.isEmptyBlock(targetPos.relative(facing))) finalPos = targetPos.relative(facing);
		if (!world.isEmptyBlock(finalPos)) return false;

		if (!BlockUtils.mayEdit(world, finalPos, caster) || !spellRing.taxCaster(world, spell, true)) return false;

		if (!BlockUtils.placeBlock(world, finalPos, ModBlocks.LIGHT.defaultBlockState(), BlockUtils.makePlacer(world, finalPos, caster))) return false;
		if (world.getBlockEntity(finalPos) instanceof TileLight light) light.setModule(instance);

		world.playSound(null, targetPos, ModSounds.SPARKLE, SoundSource.AMBIENT, 1f, 1f);

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		BlockPos position = spell.getTargetPos();
		Direction facing = spell.getFaceHit();

		if (position == null) return;

		BlockPos finalPos = position;
		if (facing != null && world.isEmptyBlock(position.relative(facing))) finalPos = position.relative(facing);

		ParticleBuilder glitter = new ParticleBuilder(30);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setAlphaFunction(new InterpFloatInOut(0.3f, 0.3f));
		glitter.enableMotionCalculation();
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(Vec3.atLowerCornerOf(finalPos).add(0.5, 0.5, 0.5)), 500, 0, (i, build) -> {
			double radius = 1;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			build.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.2f, 1f), 0f));
			build.setMotion(new Vec3(x, RandUtil.nextDouble(-radius, radius), z).normalize().scale(RandUtil.nextFloat()));
			build.setAcceleration(Vec3.ZERO);
			build.setLifetime(20);
			build.setDeceleration(new Vec3(0.4, 0.4, 0.4));

			if (RandUtil.nextBoolean()) {
				build.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
			} else {
				build.setColorFunction(new InterpColorHSV(instance.getSecondaryColor(), instance.getPrimaryColor()));
			}
		});
	}
}

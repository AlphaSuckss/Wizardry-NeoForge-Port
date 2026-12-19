package com.teamwizardry.wizardry.common.module.effects;

import net.minecraft.tags.BlockTags;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextRing;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "effect_frost")
public class ModuleEffectFrost implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_extend_time"};
	}

	@ModuleOverride("shape_zone_run")
	public boolean onRunZone(Level world, SpellData data, SpellRing ring, @ContextRing SpellRing childRing) {
		if (world.isClientSide) return false;

		double aoe = ring.getAttributeValue(world, AttributeRegistry.AREA, data);
		double range = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		Vec3 targetPos = data.getTarget(world);

		if (targetPos == null) return false;

		Vec3 min = targetPos.subtract(aoe, range, aoe);
		Vec3 max = targetPos.add(aoe, range, aoe);

		List<Entity> entities = world.getEntities(null, new AABB(min, max));
		for (Entity entity : entities) {
			entity.clearFire();
			if (entity instanceof LivingEntity) {
				if (!((LivingEntity) entity).hasEffect(ModPotions.SLIPPERY) && entity.distanceToSqr(targetPos.x, targetPos.y, targetPos.z) <= aoe * aoe) {

					double time = childRing.getAttributeValue(world, AttributeRegistry.DURATION, data) * 10;
					world.playSound(null, entity.blockPosition(), ModSounds.FROST_FORM, SoundSource.NEUTRAL, 1, 1);
					((LivingEntity) entity).addEffect(new MobEffectInstance(ModPotions.SLIPPERY, (int) time, 0, true, false));
				}
			}
		}
		return false;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);
		BlockPos targetPos = spell.getTargetPos();
		Entity caster = spell.getCaster(world);

		double range = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell) / 2;
		int reach = Mth.ceil(range);
		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity != null) {
			world.playSound(null, targetEntity.blockPosition(), ModSounds.FROST_FORM, SoundSource.NEUTRAL, 1, 1);
			targetEntity.clearFire();
			if (targetEntity instanceof LivingEntity) {
				((LivingEntity) targetEntity).addEffect(new MobEffectInstance(ModPotions.SLIPPERY, (int) time, 0, true, false));
			}
		}

		if (targetPos != null) {
			world.playSound(null, targetPos, ModSounds.FROST_FORM, SoundSource.NEUTRAL, 1, 1);
			for (BlockPos pos : BlockPos.betweenClosed(targetPos.offset(-reach, -reach, -reach), targetPos.offset(reach, reach, reach))) {
				pos = pos.immutable();
				double dist = pos.distSqr(targetPos);
				if (dist > range) continue;

				for (Direction facing : Direction.values()) {
					BlockState state = world.getBlockState(pos.relative(facing));
					if (state.is(BlockTags.FIRE)) {
						BlockUtils.breakBlock(world, pos.relative(facing), state, BlockUtils.makeBreaker(world, pos, caster));
					}
				}

				BlockPos up = pos.relative(Direction.UP);
				if (world.getBlockState(pos).isFaceSturdy(world, pos, Direction.UP) && world.isEmptyBlock(up) && Blocks.SNOW.defaultBlockState().canSurvive(world, up)) {
					int layerSize = (int) (Math.max(1, Math.min(8, Math.max(1, (dist / range) * 6.0))));
					layerSize = Math.max(1, Math.min(layerSize + RandUtil.nextInt(-1, 1), 8));
					BlockUtils.placeBlock(world, up, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layerSize), BlockUtils.makePlacer(world, up, caster));
				}

				if (world.getBlockState(pos).getBlock() == Blocks.WATER && world.getFluidState(pos).isSource()) {
					BlockUtils.placeBlock(world, pos, Blocks.ICE.defaultBlockState(), BlockUtils.makePlacer(world, pos, caster));
				}
			}
		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(1);
		glitter.setAlphaFunction(new InterpFloatInOut(0.0f, 0.1f));
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.enableMotionCalculation();
		glitter.setScaleFunction(new InterpScale(1, 0));
		glitter.setAcceleration(new Vec3(0, -0.02, 0));
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), RandUtil.nextInt(5, 15), 0, (aFloat, particleBuilder) -> {
			double radius = 2;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			glitter.setScale(RandUtil.nextFloat());
			glitter.setPositionOffset(new Vec3(x, RandUtil.nextDouble(-2, 2), z));
			glitter.setLifetime(RandUtil.nextInt(50, 100));
			Vec3 direction = position.add(glitter.getPositionOffset()).subtract(position).normalize().scale(1 / 5.0);
			glitter.addMotion(direction.scale(RandUtil.nextDouble(0.5, 1)));
		});

	}
}

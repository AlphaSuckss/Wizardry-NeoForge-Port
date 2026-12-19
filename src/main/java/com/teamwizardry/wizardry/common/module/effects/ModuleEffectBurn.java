package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.Color;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.FACE_HIT;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_burn")
public class ModuleEffectBurn implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_extend_time"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {

		Entity targetEntity = spell.getVictim(world);
		BlockPos targetPos = spell.getTargetPos();
		Entity caster = spell.getCaster(world);
		Direction facing = spell.getData(FACE_HIT);

		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell) / 2.0;
		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell);

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity != null) {
			targetEntity.igniteForSeconds((int) time);
			world.playSound(null, targetEntity.blockPosition(), ModSounds.FIRE, SoundSource.NEUTRAL, RandUtil.nextFloat(0.35f, 0.75f), RandUtil.nextFloat(0.35f, 1.5f));
		}

		if (targetPos != null) {
			for (int x = (int) area; x >= -area; x--)
				for (int y = (int) area; y >= -area; y--)
					for (int z = (int) area; z >= -area; z--) {
						BlockPos pos = targetPos.offset(x, y, z);
						double dist = Math.sqrt(pos.distSqr(targetPos));
						if (dist > area) continue;
						if (facing != null) {
							if (!world.isEmptyBlock(pos.relative(facing))) continue;
							BlockUtils.placeBlock(world, pos.relative(facing), Blocks.FIRE.defaultBlockState(), BlockUtils.makePlacer(world, pos, caster));
						} else for (Direction face : Direction.values()) {
							if (world.getBlockState(pos.relative(face)).getBlock() == Blocks.SNOW) {
								BlockUtils.placeBlock(world, pos.relative(face), Blocks.AIR.defaultBlockState(), BlockUtils.makePlacer(world, pos, caster));
							}
						}
					}
			world.playSound(null, targetPos, ModSounds.FIRE, SoundSource.AMBIENT, 0.5f, RandUtil.nextFloat());
		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		Color color = instance.getPrimaryColor();
		if (RandUtil.nextBoolean()) color = instance.getSecondaryColor();

		LibParticles.EFFECT_BURN(world, position, color);
	}
}

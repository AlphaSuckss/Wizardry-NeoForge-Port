package com.teamwizardry.wizardry.common.module.effects;

import net.minecraft.world.level.block.LevelEvent;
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
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_thrive")
public class ModuleEffectThrive implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		BlockPos targetPos = spell.getTargetPos();
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);
		Vec3 pos = spell.getTarget(world);

		if (pos == null) return true;

		if (targetEntity instanceof LivingEntity) {
			double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 2;

			if (!spellRing.taxCaster(world, spell, true)) return false;

			((LivingEntity) targetEntity).heal((float) potency);
			world.playSound(null, BlockPos.containing(pos), ModSounds.HEAL, SoundSource.NEUTRAL, 1, 1);
		}

		if (targetPos != null) {
			// A beam goes past the crop and hits the farmland.
			BlockPos above = targetPos.above();
			if (!canGrow(world, targetPos) && !canGrow(world, above)) return true;
			if (!spellRing.taxCaster(world, spell, true)) return false;
			if (!(world instanceof ServerLevel server)) return true;
			grow(server, targetPos, caster);
			grow(server, above, caster);
			world.playSound(null, BlockPos.containing(pos), ModSounds.HEAL, SoundSource.NEUTRAL, 1, 1);
		}
		return true;
	}

	private static boolean canGrow(Level world, BlockPos pos) {
		Block block = world.getBlockState(pos).getBlock();
		return block instanceof BonemealableBlock || block instanceof BushBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock;
	}

	private static void grow(ServerLevel world, BlockPos pos, @Nullable Entity caster) {
		if (!canGrow(world, pos) || caster instanceof ServerPlayer player && !BlockUtils.hasEditPermission(pos, player)) return;
		if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), world, pos)) {
			world.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
			return;
		}
		// Plants that bone meal does not work on grow at their top.
		Block block = world.getBlockState(pos).getBlock();
		while (world.getBlockState(pos.above()).is(block)) pos = pos.above();
		if (world.getBlockState(pos).isRandomlyTicking()) world.getBlockState(pos).randomTick(world, pos, world.random);
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);


		if (position == null) return;
		LibParticles.EFFECT_REGENERATE(world, position, instance.getPrimaryColor());
	}
}

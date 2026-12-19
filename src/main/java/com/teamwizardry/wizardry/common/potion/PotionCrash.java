package com.teamwizardry.wizardry.common.potion;

import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.core.DamageSourceMana;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Landing hits everyone around instead. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionCrash extends PotionBase {
	public PotionCrash() {
		super(MobEffectCategory.BENEFICIAL, 0x8C680F);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
	public static void fall(LivingFallEvent event) {
		LivingEntity faller = event.getEntity();
		MobEffectInstance crash = faller.getEffect(ModPotions.CRASH);
		if (crash == null) return;
		MobEffectInstance jump = faller.getEffect(MobEffects.JUMP);
		float damage = Mth.clamp((event.getDistance() - 3 - (jump == null ? 0 : jump.getAmplifier() + 1)) * event.getDamageMultiplier() * 2, 0, 10);
		if (damage <= 0) return;
		float range = damage / 10 + Math.max(crash.getAmplifier(), 5);
		event.setDamageMultiplier(event.getDamageMultiplier() / (crash.getAmplifier() + 2));
		for (LivingEntity entity : faller.level().getEntitiesOfClass(LivingEntity.class, faller.getBoundingBox().inflate(range * 2), e -> e != faller && e.onGround())) {
			entity.hurt(DamageSourceMana.crash(faller), range);
			entity.setDeltaMovement(entity.getDeltaMovement().x, range / 10.0, entity.getDeltaMovement().z);
			entity.hurtMarked = true;
		}
		if (faller.level().isClientSide) return;
		BlockPos center = faller.blockPosition();
		int reach = (int) range;
		Level world = faller.level();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -2, -reach), center.offset(reach, 0, reach))) {
			// Every third block is enough to see it.
			if (Math.floorMod(pos.getX() + pos.getZ(), 3) != 0) continue;
			BlockState state = world.getBlockState(pos);
			if (state.isCollisionShapeFullBlock(world, pos) && world.getBlockState(pos.above()).isAir()) world.levelEvent(2001, pos.immutable(), Block.getId(state));
		}
	}
}

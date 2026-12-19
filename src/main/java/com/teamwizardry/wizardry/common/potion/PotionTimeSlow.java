package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.events.SpellCastEvent;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import javax.annotation.Nullable;

/** Slows everything an entity does. At level 20 it is frozen. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionTimeSlow extends PotionBase {
	public PotionTimeSlow() {
		super(MobEffectCategory.BENEFICIAL, 0xE8CA0D);
	}

	@Override
	public void onEffectStarted(LivingEntity entity, int amplifier) {
		if (amplifier >= 19 && entity instanceof Creeper creeper) creeper.setSwellDir(-1);
		entity.level().playSound(null, entity.blockPosition(), ModSounds.SLOW_MOTION_IN, SoundSource.NEUTRAL, 1, 1);
	}

	@Override
	public void onEnd(LivingEntity entity, int amplifier) {
		entity.level().playSound(null, entity.blockPosition(), ModSounds.SLOW_MOTION_OUT, SoundSource.NEUTRAL, 1, 1);
	}

	/** @return how fast time runs for the entity: 0 is frozen, -1 is not affected */
	public static float timeScale(@Nullable Entity entity) {
		MobEffectInstance effect = entity instanceof LivingEntity living ? living.getEffect(ModPotions.TIME_SLOW) : null;
		if (effect == null) return -1;
		return effect.getAmplifier() >= 19 ? 0 : 1 / (effect.getAmplifier() + 1.5f);
	}

	private static boolean isFrozen(@Nullable Entity entity) {
		return timeScale(entity) == 0;
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void fall(LivingFallEvent event) {
		float scale = timeScale(event.getEntity());
		if (scale >= 0) event.setDistance(event.getDistance() * scale);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
		if (isFrozen(event.getPlayer())) event.setCanPickup(TriState.FALSE);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onJump(LivingEvent.LivingJumpEvent event) {
		if (isFrozen(event.getEntity())) event.getEntity().setDeltaMovement(Vec3.ZERO);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onItemUse(LivingEntityUseItemEvent.Start event) {
		if (isFrozen(event.getEntity())) event.setCanceled(true);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onAttack(AttackEntityEvent event) {
		if (isFrozen(event.getEntity())) event.setCanceled(true);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onSpell(SpellCastEvent event) {
		if (isFrozen(event.getSpellData().getCaster(event.getWorld()))) event.setCanceled(true);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onTick(EntityTickEvent.Pre event) {
		Entity entity = event.getEntity();
		float scale = timeScale(entity);
		if (scale < 0) return;
		LivingEntity living = (LivingEntity) entity;
		if (scale > 0) {
			if (!living.isNoGravity()) living.setDeltaMovement(living.getDeltaMovement().add(0, living.getGravity() * (1 - scale), 0));
			return;
		}
		// Players keep ticking, or their connection would break. Their moves are stopped by the events above.
		if (living instanceof Player || living.isDeadOrDying() || living instanceof EnderDragon dragon && dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING) return;
		event.setCanceled(true);
		freezeTick(living);
	}

	private static void freezeTick(LivingEntity entity) {
		if (entity.hurtTime > 0) entity.hurtTime--;
		if (entity.invulnerableTime > 0) entity.invulnerableTime--;
		entity.setOldPosAndRot();
		entity.yBodyRotO = entity.yBodyRot;
		entity.yHeadRotO = entity.yHeadRot;
		entity.oAttackAnim = entity.attackAnim;
		MobEffectInstance effect = entity.getEffect(ModPotions.TIME_SLOW);
		if (effect != null && !effect.tick(entity, () -> {
		}) && !entity.level().isClientSide) entity.removeEffect(ModPotions.TIME_SLOW);
		if (entity instanceof EnderDragon dragon && dragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.HOLDING_PATTERN) dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
	}
}

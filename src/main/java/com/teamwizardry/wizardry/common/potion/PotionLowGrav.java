package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Slow falling, high jumps and walking on water. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionLowGrav extends PotionBase {
	public PotionLowGrav() {
		super(MobEffectCategory.BENEFICIAL, 0x469CD6);
	}

	@SubscribeEvent
	public static void tick(EntityTickEvent.Pre event) {
		if (!(event.getEntity() instanceof LivingEntity entity)) return;
		MobEffectInstance effect = entity.getEffect(ModPotions.LOW_GRAVITY);
		if (effect == null) return;
		Level world = entity.level();
		AABB box = entity.getBoundingBox();
		Vec3 motion = entity.getDeltaMovement();
		if (motion.y < 0.5 && world.containsAnyLiquid(box.move(0, 0.125, 0))) {
			entity.setDeltaMovement(motion.x, motion.y + 0.15, motion.z);
		} else if (motion.y < 0 && world.containsAnyLiquid(box.move(0, -0.05, 0))) {
			entity.setDeltaMovement(motion.x, 0, motion.z);
			entity.setOnGround(true);
		} else if (motion.y < 0 && world.containsAnyLiquid(box.move(0, motion.y - 0.1, 0))) {
			entity.setPos(entity.getX(), Math.floor(entity.getY()), entity.getZ());
			entity.setDeltaMovement(motion.x, motion.y / 5, motion.z);
			entity.setOnGround(true);
		} else if (motion.y < 0) {
			entity.setDeltaMovement(motion.x, Math.max(motion.y, effect.getAmplifier() * -0.1), motion.z);
		}
		entity.fallDistance = 0;
	}

	@SubscribeEvent
	public static void jump(LivingEvent.LivingJumpEvent event) {
		LivingEntity entity = event.getEntity();
		MobEffectInstance effect = entity.getEffect(ModPotions.LOW_GRAVITY);
		if (effect != null) entity.setDeltaMovement(entity.getDeltaMovement().x, Math.max(0.42, effect.getAmplifier() / 3.0), entity.getDeltaMovement().z);
	}

	@SubscribeEvent
	public static void fall(LivingFallEvent event) {
		MobEffectInstance effect = event.getEntity().getEffect(ModPotions.LOW_GRAVITY);
		if (effect != null) event.setDistance((float) (event.getDistance() / (effect.getAmplifier() + 0.5)));
	}
}

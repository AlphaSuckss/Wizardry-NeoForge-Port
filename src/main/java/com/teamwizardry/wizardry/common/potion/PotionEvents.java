package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import javax.annotation.Nullable;

/** Tells effects that they ended. */
@EventBusSubscriber(modid = Wizardry.MODID)
public final class PotionEvents {
	private PotionEvents() {
	}

	private static void end(LivingEntity entity, @Nullable MobEffectInstance effect) {
		if (effect != null && !entity.level().isClientSide && effect.getEffect().value() instanceof PotionBase potion) potion.onEnd(entity, effect.getAmplifier());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void removed(MobEffectEvent.Remove event) {
		end(event.getEntity(), event.getEffectInstance());
	}

	@SubscribeEvent
	public static void expired(MobEffectEvent.Expired event) {
		end(event.getEntity(), event.getEffectInstance());
	}
}

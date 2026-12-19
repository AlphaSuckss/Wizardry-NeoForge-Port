package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import javax.annotation.Nullable;

/**
 * Lets an entity walk through blocks. The ground still carries it, unless it sneaks.
 * The collision change itself is in {@code BlockStateBaseMixin}.
 */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionPhase extends PotionBase {
	public PotionPhase() {
		super(MobEffectCategory.BENEFICIAL, 0xDAEFE7);
	}

	public static boolean isPhasing(@Nullable Entity entity) {
		return entity instanceof LivingEntity living && living.hasEffect(ModPotions.PHASE);
	}

	@SubscribeEvent
	public static void tick(EntityTickEvent.Post event) {
		Entity entity = event.getEntity();
		if (!isPhasing(entity)) return;
		entity.fallDistance = 0;
		// Sinking through the floor is slow.
		Vec3 motion = entity.getDeltaMovement();
		if (entity.isShiftKeyDown() && motion.y < -0.1 && !entity.level().getBlockState(entity.getOnPos()).isAir()) entity.setDeltaMovement(motion.x, -0.1, motion.z);
	}
}

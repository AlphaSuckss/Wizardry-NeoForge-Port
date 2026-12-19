package com.teamwizardry.wizardry.common.potion;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/** Speed, and one sure critical hit. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionGrace extends PotionBase {
	public PotionGrace() {
		super(MobEffectCategory.BENEFICIAL, 0xDD5B23);
		addAttributeModifier(Attributes.MOVEMENT_SPEED, Wizardry.location("effect.grace"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	@Override
	public void onEffectStarted(LivingEntity entity, int amplifier) {
		entity.level().playSound(null, entity.blockPosition(), ModSounds.GOOD_ETHEREAL_CHILLS, SoundSource.PLAYERS, 1, 1);
	}

	@SubscribeEvent
	public static void onCrit(CriticalHitEvent event) {
		if (!event.getEntity().hasEffect(ModPotions.GRACE)) return;
		event.setDamageMultiplier(1.5f);
		event.setCriticalHit(true);
		if (!event.getEntity().level().isClientSide) event.getEntity().removeEffect(ModPotions.GRACE);
	}
}

package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Endless mana while it lasts, and a nasty crash after. */
public class PotionSteroid extends PotionBase {
	public PotionSteroid() {
		super(MobEffectCategory.BENEFICIAL, 0xDD5B23);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(LivingEntity entity, int amplifier) {
		ManaManager.forObject(entity).setMana(ManaManager.getMaxMana(entity)).setBurnout(0).close();
		return true;
	}

	@Override
	public void onEnd(LivingEntity entity, int amplifier) {
		if (entity.isDeadOrDying()) return;
		ManaManager.forObject(entity).setMana(0).setBurnout(ManaManager.getMaxBurnout(entity)).close();
		// The effect list is being changed right now, so add to it after this tick.
		MinecraftServer server = entity.getServer();
		if (server == null) return;
		server.tell(new TickTask(server.getTickCount(), () -> {
			if (entity.isRemoved() || entity.isDeadOrDying()) return;
			entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 3, true, true));
			entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3, true, true));
			entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 3, true, true));
			entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 3, true, true));
			if (!entity.hasInfiniteMaterials()) entity.setHealth(0.5f);
		}));
	}
}

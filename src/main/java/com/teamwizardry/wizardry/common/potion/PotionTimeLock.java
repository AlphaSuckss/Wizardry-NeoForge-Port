package com.teamwizardry.wizardry.common.potion;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Shown while an entity is time locked, see {@link com.teamwizardry.wizardry.common.core.TimeLock}. Its items stay where they are. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class PotionTimeLock extends PotionBase {
	public PotionTimeLock() {
		super(MobEffectCategory.HARMFUL, 0x00003C);
	}

	@SubscribeEvent
	public static void dropItem(ItemTossEvent event) {
		Player player = event.getPlayer();
		if (!player.hasEffect(ModPotions.TIME_LOCK) || player.isDeadOrDying()) return;
		// The stack has left the inventory already. What does not fit back in is dropped after all.
		if (!player.getInventory().add(event.getEntity().getItem())) return;
		event.setCanceled(true);
	}

	@SubscribeEvent
	public static void itemPick(ItemEntityPickupEvent.Pre event) {
		if (event.getPlayer().hasEffect(ModPotions.TIME_LOCK)) event.setCanPickup(TriState.FALSE);
	}
}

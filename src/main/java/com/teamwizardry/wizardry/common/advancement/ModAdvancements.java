package com.teamwizardry.wizardry.common.advancement;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

@EventBusSubscriber(modid = Wizardry.MODID)
public final class ModAdvancements {
	private ModAdvancements() {
	}

	public static void grant(ServerPlayer player, String name) {
		AdvancementHolder advancement = player.server.getAdvancements().get(Wizardry.location(name));
		if (advancement == null) return;
		AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
		if (progress.isDone()) return;
		for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(advancement, criterion);
	}

	@SubscribeEvent
	public static void onPickup(ItemEntityPickupEvent.Post event) {
		if (event.getPlayer() instanceof ServerPlayer player && event.getOriginalStack().getItem() instanceof IPickupAchievement item) grant(player, item.getAdvancementOnPickup());
	}
}

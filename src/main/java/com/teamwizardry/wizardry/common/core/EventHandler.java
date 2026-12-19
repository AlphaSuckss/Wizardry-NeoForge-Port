package com.teamwizardry.wizardry.common.core;

import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.teamwizardry.wizardry.init.ModEntities;
import net.minecraft.nbt.CompoundTag;
import java.util.List;
import java.util.ArrayList;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.TeleportUtil;
import com.teamwizardry.wizardry.crafting.burnable.EntityBurnableItem;
import com.teamwizardry.wizardry.crafting.burnable.FireRecipes;
import com.teamwizardry.wizardry.crafting.mana.ManaRecipes;
import com.teamwizardry.wizardry.init.ModDimensions;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = Wizardry.MODID)
public final class EventHandler {
	/** Saved in players who fell between the worlds, with the time. Their next fall does not hurt. */
	private static final String FALL_RESETTER = "wizardry.fell_between_worlds";
	private static final List<ItemEntity> BURNABLES = new ArrayList<>();
	/** Players who were fast enough to fall through the bedrock. */
	private static final Set<UUID> FAST_FALLERS = new HashSet<>();

	private EventHandler() {
	}

	public static void sendToUnderworld(Entity entity) {
		if (entity instanceof Player player) protectFall(player);
		TeleportUtil.teleportToDimension(entity, ModDimensions.UNDERWORLD, 0, 300, 0);
	}

	private static void protectFall(Player player) {
		player.getPersistentData().putLong(FALL_RESETTER, player.level().getGameTime());
	}

	private static boolean isFallProtected(Player player) {
		return player.getPersistentData().contains(FALL_RESETTER);
	}

	@SubscribeEvent
	public static void addReloadListeners(AddReloadListenerEvent event) {
		event.addListener(new ManaRecipes());
		event.addListener(new FireRecipes());
	}

	@SubscribeEvent
	public static void redstoneHandler(EntityJoinLevelEvent event) {
		if (event.getLevel().isClientSide || event.getEntity().getType() != EntityType.ITEM || !(event.getEntity() instanceof ItemEntity item)) return;
		if (EntityBurnableItem.isBurnable(item.getItem())) BURNABLES.add(item);
	}

	/** Whoever dropped an item may still change it, so this waits until they are done. */
	@SubscribeEvent
	public static void swapBurnables(ServerTickEvent.Post event) {
		if (BURNABLES.isEmpty()) return;
		List<ItemEntity> items = List.copyOf(BURNABLES);
		BURNABLES.clear();
		for (ItemEntity item : items) {
			CompoundTag tag = item.saveWithoutId(new CompoundTag());
			// The give command drops items that nobody can pick up.
			if (item.isRemoved() || tag.getShort("PickupDelay") == Short.MAX_VALUE || !EntityBurnableItem.isBurnable(item.getItem())) continue;
			tag.remove("UUID");
			EntityBurnableItem newItem = new EntityBurnableItem(ModEntities.BURNABLE_ITEM, item.level());
			newItem.load(tag);
			item.discard();
			item.level().addFreshEntity(newItem);
		}
	}

	@SubscribeEvent
	public static void onStop(ServerStoppedEvent event) {
		BURNABLES.clear();
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void playerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if (player.level().dimension() == ModDimensions.UNDERWORLD && player.getY() < 0) {
			leaveUnderworld(player);
			return;
		}
		if (player.level().dimension() == Level.OVERWORLD && ConfigValues.underworldFallSpeed <= 0) fallThroughBedrock(player);

		// Clouds and water end a fall without any damage. Players can be on the ground a tick before they are hurt, so this waits until the fall is over.
		if (isFallProtected(player) && player.fallDistance <= 0 && (player.onGround() || player.isInWater()) && Math.abs(player.level().getGameTime() - player.getPersistentData().getLong(FALL_RESETTER)) > 40) player.getPersistentData().remove(FALL_RESETTER);
		// Players hang in the air while the chunks load after crossing between the worlds, and these effects make them drift.
		if (isFallProtected(player) || player.hasEffect(ModPotions.LOW_GRAVITY) || player.hasEffect(ModPotions.TIME_SLOW) || player.hasEffect(ModPotions.BOUNCING)) PosUtils.allowFloating(player);

		for (ItemStack stack : player.getInventory().items) {
			if (!stack.is(ModItems.LEVITATION_ORB)) continue;
			if (stack.getDamageValue() + 1 > stack.getMaxDamage()) {
				stack.shrink(1);
				continue;
			}
			if (player.level().getGameTime() % 10 == 0) stack.setDamageValue(stack.getDamageValue() + 1);
			MobEffectInstance effect = player.getEffect(ModPotions.LOW_GRAVITY);
			if (effect == null || effect.endsWithin(5)) player.addEffect(new MobEffectInstance(ModPotions.LOW_GRAVITY, 20, 3, false, false));
			break;
		}
	}

	private static void leaveUnderworld(ServerPlayer player) {
		ServerLevel overworld = player.server.overworld();
		BlockPos spawn = player.isRespawnForced() && player.getRespawnPosition() != null && player.getRespawnDimension() == Level.OVERWORLD ? player.getRespawnPosition() : overworld.getSharedSpawnPos();
		protectFall(player);
		TeleportUtil.teleportToDimension(player, Level.OVERWORLD, spawn.getX() + player.getRandom().nextGaussian() * 16, 300, spawn.getZ() + player.getRandom().nextGaussian() * 16);
	}

	private static void fallThroughBedrock(ServerPlayer player) {
		UUID id = player.getUUID();
		double speed = player.getKnownMovement().y;
		// The way down to the bedrock can take longer than servers allow.
		if (speed < -1) PosUtils.allowFloating(player);
		if (speed < ConfigValues.underworldFallSpeed) FAST_FALLERS.add(id);
		if (!FAST_FALLERS.contains(id)) return;
		if (PosUtils.checkNeighborBlocksThoroughly(player.level(), player.blockPosition(), Blocks.BEDROCK) != null) {
			FAST_FALLERS.remove(id);
			sendToUnderworld(player);
		} else if (speed > ConfigValues.underworldFallSpeed) FAST_FALLERS.remove(id);
	}

	@SubscribeEvent
	public static void onDamage(LivingIncomingDamageEvent event) {
		if (!(event.getEntity() instanceof Player player) || !isFallProtected(player)) return;
		if (player.getY() < player.level().getMinBuildHeight() || player.getY() > player.level().getMaxBuildHeight()) event.setCanceled(true);
		else if (event.getSource().is(DamageTypeTags.IS_FALL)) {
			player.getPersistentData().remove(FALL_RESETTER);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onFlyFall(PlayerFlyableFallEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != Level.OVERWORLD || player.getY() > player.level().getMinBuildHeight()) return;
		if (PosUtils.checkNeighborBlocksThoroughly(player.level(), player.blockPosition(), Blocks.BEDROCK) == null) return;
		sendToUnderworld(player);
		player.addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 100, 0, true, false));
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		FAST_FALLERS.remove(event.getEntity().getUUID());
	}
}

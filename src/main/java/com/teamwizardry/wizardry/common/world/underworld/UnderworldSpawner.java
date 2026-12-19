package com.teamwizardry.wizardry.common.world.underworld;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModDimensions;
import com.teamwizardry.wizardry.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Fairies, spirit wights and unicorns come to players in the Underworld. */
@EventBusSubscriber(modid = Wizardry.MODID)
public final class UnderworldSpawner {
	private UnderworldSpawner() {
	}

	@SubscribeEvent
	public static void tick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel world) || world.dimension() != ModDimensions.UNDERWORLD || !world.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
		for (ServerPlayer player : world.players()) {
			if (player.isSpectator()) continue;
			if (shouldSpawn(world, player, ModEntities.FAIRY, 15, 64)) spawnFairy(world, player);
			if (world.getDifficulty() != Difficulty.PEACEFUL) {
				if (shouldSpawn(world, player, ModEntities.SPIRIT_WIGHT, 1, 128)) spawnWight(world, player);
				if (shouldSpawn(world, player, ModEntities.UNICORN, 3, 64)) spawnUnicorn(world, player);
			}
		}
	}

	private static boolean shouldSpawn(ServerLevel world, ServerPlayer player, EntityType<? extends Mob> type, int limit, double range) {
		return world.random.nextInt(300) == 0 && world.getEntities(type, player.getBoundingBox().inflate(range), mob -> true).size() < limit;
	}

	private static boolean spawn(ServerLevel world, EntityType<? extends Mob> type, BlockPos pos, boolean stays) {
		if (!world.isLoaded(pos)) return false;
		Mob mob = type.spawn(world, pos, MobSpawnType.NATURAL);
		if (mob != null && stays) mob.setPersistenceRequired();
		return mob != null;
	}

	/** Fairies appear in the air, above the clouds. */
	private static void spawnFairy(ServerLevel world, ServerPlayer player) {
		BlockPos pos = BlockPos.containing(player.getX() + Mth.nextInt(world.random, -64, 64), Mth.nextInt(world.random, 110, 150), player.getZ() + Mth.nextInt(world.random, -64, 64));
		if (world.isLoaded(pos) && world.isEmptyBlock(pos)) spawn(world, ModEntities.FAIRY, pos, false);
	}

	/** Wights appear far away, at about the height of the player. */
	private static void spawnWight(ServerLevel world, ServerPlayer player) {
		BlockPos offset = new BlockPos(Mth.nextInt(world.random, -128, 128), Mth.nextInt(world.random, -10, 10), Mth.nextInt(world.random, -128, 128));
		if (offset.distSqr(BlockPos.ZERO) > 64 * 64) spawn(world, ModEntities.SPIRIT_WIGHT, player.blockPosition().offset(offset), false);
	}

	/** Unicorns stand on the clouds around the player. */
	private static void spawnUnicorn(ServerLevel world, ServerPlayer player) {
		for (int tries = 0; tries < 50; tries++) {
			double angle = world.random.nextDouble() * Math.PI * 2;
			double distance = Mth.nextDouble(world.random, 30, 64);
			int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
			int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
			if (!world.hasChunk(x >> 4, z >> 4)) continue;
			int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			if (y > world.getMinBuildHeight() && spawn(world, ModEntities.UNICORN, new BlockPos(x, y, z), false)) return;
		}
	}
}

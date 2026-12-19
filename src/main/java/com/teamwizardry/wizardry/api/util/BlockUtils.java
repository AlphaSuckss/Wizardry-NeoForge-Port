package com.teamwizardry.wizardry.api.util;

import net.minecraft.resources.ResourceLocation;
import java.util.stream.Collectors;
import java.util.Objects;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Items;
import java.util.List;
import com.mojang.authlib.GameProfile;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public final class BlockUtils {
	private static final UUID ID = UUID.nameUUIDFromBytes(Wizardry.MODID.getBytes(StandardCharsets.UTF_8));
	private static final GameProfile BREAKER = new GameProfile(ID, "Wizardry Block Breaker");
	private static final GameProfile PLACER = new GameProfile(ID, "Wizardry Block Placer");

	private BlockUtils() {
	}

	public static boolean isBlockBlacklistedInPhaseEffect(Block block) {
		String[] names = ConfigValues.phaseBlocksBlackList;
		PhaseBlacklist list = phaseBlacklist;
		if (list.names != names) phaseBlacklist = list = new PhaseBlacklist(names, Arrays.stream(names).map(ResourceLocation::tryParse).filter(Objects::nonNull).flatMap(name -> BuiltInRegistries.BLOCK.getOptional(name).stream()).collect(Collectors.toUnmodifiableSet()));
		return list.blocks.contains(block);
	}

	/** This is asked for every block that a phasing entity touches. The names are a new array whenever the config changes. */
	private record PhaseBlacklist(String[] names, Set<Block> blocks) {
	}

	private static volatile PhaseBlacklist phaseBlacklist = new PhaseBlacklist(null, Set.of());

	public static boolean isAnyAir(BlockState state) {
		return state.isAir() || state.is(ModBlocks.FAKE_AIR);
	}

	public static boolean isAnyAir(Level world, BlockPos pos) {
		return isAnyAir(world.getBlockState(pos));
	}

	public static boolean isAnyAir(Block block) {
		return isAnyAir(block.defaultBlockState());
	}

	private static ServerPlayer fake(Level world, BlockPos pos, GameProfile profile) {
		ServerPlayer player = FakePlayerFactory.get((ServerLevel) world, profile);
		player.moveTo(pos, 0, -90);
		return player;
	}

	/** The player that places blocks for an entity: itself if it is one. */
	public static ServerPlayer makePlacer(Level world, BlockPos pos, @Nullable Entity entity) {
		if (entity instanceof ServerPlayer player) return player;
		ServerPlayer player = fake(world, pos, PLACER);
		player.setShiftKeyDown(true);
		return player;
	}

	public static ServerPlayer makeBreaker(Level world, BlockPos pos, @Nullable Entity entity) {
		return entity instanceof ServerPlayer player ? player : fake(world, pos, BREAKER);
	}

	/** Places a block, if the player may do that and no other mod stops it. */
	public static boolean placeBlock(Level world, BlockPos pos, BlockState state, ServerPlayer player) {
		return placeBlock(world, pos, state, player, Block.UPDATE_ALL);
	}

	public static boolean placeBlock(Level world, BlockPos pos, BlockState state, ServerPlayer player, int flags) {
		if (!world.isLoaded(pos) || !hasEditPermission(pos, player)) return false;
		// What is inside would fall out, even if the block is put back afterwards.
		if (world.getBlockEntity(pos) != null) return false;

		// As when a block item is used: the neighbours only hear about it once nobody objects.
		boolean placed;
		world.captureBlockSnapshots = true;
		try {
			placed = world.setBlock(pos, state, flags);
		} finally {
			world.captureBlockSnapshots = false;
		}
		List<BlockSnapshot> snapshots = List.copyOf(world.capturedBlockSnapshots);
		world.capturedBlockSnapshots.clear();
		if (!placed || snapshots.isEmpty()) return false;

		BlockSnapshot before = snapshots.getFirst();
		if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
			world.restoringBlockSnapshots = true;
			try {
				before.restore(flags | Block.UPDATE_CLIENTS);
			} finally {
				world.restoringBlockSnapshots = false;
			}
			return false;
		}
		BlockState now = world.getBlockState(pos);
		now.onPlace(world, pos, before.getState(), false);
		world.markAndNotifyBlock(pos, world.getChunkAt(pos), before.getState(), now, flags, 512);
		return true;
	}

	/** What a block drops if it is taken as it is. */
	public static List<ItemStack> silkTouchDrops(ServerLevel world, BlockPos pos, BlockState state) {
		ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
		tool.enchant(world.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
		return Block.getDrops(state, world, pos, null, null, tool);
	}

	/** Whether a spell may change this block. Blocks of nobody are up to the events. */
	public static boolean mayEdit(Level world, BlockPos pos, @Nullable Entity entity) {
		return world.isLoaded(pos) && (!(entity instanceof ServerPlayer player) || hasEditPermission(pos, player));
	}

	/** Whether someone may open what is at a block. */
	public static boolean mayUse(Level world, BlockPos pos, Direction face, @Nullable Entity entity) {
		ServerPlayer player = makePlacer(world, pos, entity);
		if (!world.isLoaded(pos) || !world.mayInteract(player, pos)) return false;
		if (world.getBlockEntity(pos) instanceof BaseContainerBlockEntity container && !container.canOpen(player)) return false;
		PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false));
		return !NeoForge.EVENT_BUS.post(event).isCanceled() && event.getUseBlock() != TriState.FALSE;
	}

	/** Uses a block item on the side of a block. */
	public static boolean placeStack(Level world, BlockPos pos, Direction facing, ItemStack stack, @Nullable Entity entity) {
		if (!(stack.getItem() instanceof BlockItem) || world.isClientSide) return false;
		BlockPos front = pos.relative(facing);
		ServerPlayer player = makePlacer(world, front, entity);
		if (!hasEditPermission(front, player)) return false;
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(facing, 0.5), facing, pos, false);
		return stack.useOn(new BlockPlaceContext(world, player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction();
	}

	/** Breaks a block, if the player may do that and no other mod stops it. */
	public static boolean breakBlock(Level world, BlockPos pos, @Nullable BlockState oldState, ServerPlayer player) {
		if (!world.isLoaded(pos) || !(player instanceof FakePlayer) && !hasEditPermission(pos, player)) return false;
		BlockState state = oldState == null ? world.getBlockState(pos) : oldState;
		if (state.getDestroySpeed(world, pos) < 0 && !player.getAbilities().instabuild) return false;
		if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, state, player)).isCanceled()) return false;
		BlockEntity tile = world.getBlockEntity(pos);
		ItemStack tool = player.getMainHandItem().copy();
		state = state.getBlock().playerWillDestroy(world, pos, state, player);
		if (!state.onDestroyedByPlayer(world, pos, player, true, world.getFluidState(pos))) return false;
		state.getBlock().destroy(world, pos, state);
		state.getBlock().playerDestroy(world, player, pos, state, tile, tool);
		return true;
	}

	public static boolean hasEditPermission(BlockPos pos, ServerPlayer player) {
		Level world = player.level();
		if (!world.mayInteract(player, pos)) return false;
		if (world.getBlockState(pos).getDestroySpeed(world, pos) < 0 && !player.getAbilities().instabuild) return false;
		return player.mayBuild();
	}

	/** Spreads out from a block in a plane. */
	public static Set<BlockPos> blocksInSquare(BlockPos center, Direction.Axis axis, int maxBlocks, int maxRange, Predicate<BlockPos> ignore) {
		Set<BlockPos> blocks = new HashSet<>();
		if (ignore.test(center)) return blocks;
		blocks.add(center);
		Deque<BlockPos> queue = new ArrayDeque<>(blocks);
		while (!queue.isEmpty() && blocks.size() < maxBlocks) {
			BlockPos pos = queue.remove();
			for (Direction facing : Direction.values()) {
				if (facing.getAxis() == axis) continue;
				BlockPos next = pos.relative(facing);
				BlockPos offset = next.subtract(center);
				if (Math.abs(offset.getX()) > maxRange || Math.abs(offset.getY()) > maxRange || Math.abs(offset.getZ()) > maxRange) continue;
				if (blocks.contains(next) || ignore.test(next)) continue;
				blocks.add(next);
				queue.add(next);
				if (blocks.size() >= maxBlocks) break;
			}
		}
		return blocks;
	}

	public static Set<BlockPos> blocksInSquare(BlockPos center, Direction facing, int maxBlocks, int maxRange, Predicate<BlockPos> ignore) {
		return blocksInSquare(center, facing.getAxis(), maxBlocks, maxRange, ignore);
	}
}

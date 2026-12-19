package com.teamwizardry.wizardry.crafting.mana;

import net.minecraft.core.Registry;
import com.google.gson.JsonParseException;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.block.fluid.ModFluids;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Something that happens to items in a pool of mana or another fluid.
 *
 * @param extraInputs items that have to be in the pool too
 * @param output      the item it makes, or empty when it makes a block
 * @param block       the block it makes
 * @param required    how many source blocks the pool needs
 * @param consume     whether these source blocks are used up
 * @param instant     whether a whole stack is done at once when it takes no time
 */
public record FluidRecipe(ResourceLocation id, Ingredient input, List<Ingredient> extraInputs, Fluid fluid, ItemStack output, @Nullable BlockState block,
						  int duration, int required, boolean consume, boolean explode, boolean bubbling, boolean harp, boolean instant) {

	public static final StreamCodec<RegistryFriendlyByteBuf, FluidRecipe> STREAM_CODEC = StreamCodec.of(FluidRecipe::write, FluidRecipe::read);
	private static final StreamCodec<RegistryFriendlyByteBuf, List<Ingredient>> INGREDIENTS = Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list());

	private static void write(RegistryFriendlyByteBuf buffer, FluidRecipe recipe) {
		buffer.writeResourceLocation(recipe.id);
		Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input);
		INGREDIENTS.encode(buffer, recipe.extraInputs);
		buffer.writeById(BuiltInRegistries.FLUID::getId, recipe.fluid);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output);
		buffer.writeVarInt(recipe.block == null ? -1 : Block.getId(recipe.block));
		buffer.writeVarInt(recipe.duration);
		buffer.writeVarInt(recipe.required);
		for (boolean flag : new boolean[]{recipe.consume, recipe.explode, recipe.bubbling, recipe.harp, recipe.instant}) buffer.writeBoolean(flag);
	}

	private static FluidRecipe read(RegistryFriendlyByteBuf buffer) {
		ResourceLocation id = buffer.readResourceLocation();
		Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
		List<Ingredient> extraInputs = INGREDIENTS.decode(buffer);
		Fluid fluid = buffer.readById(BuiltInRegistries.FLUID::byId);
		ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
		int block = buffer.readVarInt();
		return new FluidRecipe(id, input, extraInputs, fluid, output, block < 0 ? null : Block.stateById(block), buffer.readVarInt(), buffer.readVarInt(),
				buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean());
	}

	public static FluidRecipe fromJson(ResourceLocation id, JsonObject json, DynamicOps<JsonElement> ops) {
		List<Ingredient> extraInputs = new ArrayList<>();
		for (JsonElement extra : GsonHelper.getAsJsonArray(json, "extraInputs", new JsonArray())) extraInputs.add(Ingredient.CODEC.parse(ops, extra).getOrThrow());
		JsonObject output = GsonHelper.getAsJsonObject(json, "output");
		boolean isBlock = output.has("block");
		return new FluidRecipe(id,
				Ingredient.CODEC_NONEMPTY.parse(ops, json.get("input")).getOrThrow(),
				extraInputs,
				json.has("fluid") ? find(BuiltInRegistries.FLUID, GsonHelper.getAsString(json, "fluid")) : ModFluids.MANA.source,
				isBlock ? ItemStack.EMPTY : ItemStack.STRICT_CODEC.parse(ops, output).getOrThrow(),
				isBlock ? find(BuiltInRegistries.BLOCK, GsonHelper.getAsString(output, "block")).defaultBlockState() : null,
				GsonHelper.getAsInt(json, "duration", 100),
				GsonHelper.getAsInt(json, "required", 1),
				GsonHelper.getAsBoolean(json, "consume", false),
				GsonHelper.getAsBoolean(json, "explode", false),
				GsonHelper.getAsBoolean(json, "bubbling", true),
				GsonHelper.getAsBoolean(json, "harp", true),
				GsonHelper.getAsBoolean(json, "instant", true));
	}

	private static <T> T find(Registry<T> registry, String name) {
		return registry.getOptional(ResourceLocation.parse(name)).orElseThrow(() -> new JsonParseException("There is no " + name));
	}

	private boolean isOutput(ItemStack stack) {
		return stack.is(output.getItem()) && ItemMod.getVariant(stack) == ItemMod.getVariant(output);
	}

	private List<Ingredient> allInputs() {
		List<Ingredient> all = new ArrayList<>(extraInputs);
		all.add(input);
		return all;
	}

	/** Finds one of each input. Returns how many items of each entity are needed, or null if something is missing. */
	@Nullable
	private Map<ItemEntity, Integer> findInputs(List<ItemEntity> items) {
		Map<ItemEntity, Integer> used = new LinkedHashMap<>();
		for (Ingredient ingredient : allInputs()) {
			ItemEntity found = null;
			for (ItemEntity entity : items) {
				ItemStack stack = entity.getItem();
				if (!entity.isRemoved() && stack.getCount() > used.getOrDefault(entity, 0) && ingredient.test(stack) && (output.isEmpty() || !isOutput(stack))) {
					found = entity;
					break;
				}
			}
			if (found == null) return null;
			used.merge(found, 1, Integer::sum);
		}
		return used;
	}

	/** Finds source blocks in the pool around a position, up to the number that is needed. */
	private Set<BlockPos> findSources(Level world, BlockPos pos) {
		BlockPos top = pos;
		while (fluid.isSame(world.getFluidState(top.above()).getType())) top = top.above();
		Set<BlockPos> sources = new LinkedHashSet<>();
		Set<BlockPos> visited = new HashSet<>(Set.of(top));
		Deque<BlockPos> open = new ArrayDeque<>(visited);
		while (sources.size() < required && !open.isEmpty() && visited.size() < 1000) {
			BlockPos point = open.poll();
			FluidState state = world.getFluidState(point);
			if (!fluid.isSame(state.getType())) continue;
			if (state.isSource()) sources.add(point);
			for (Direction side : Direction.values())
				if (visited.add(point.relative(side))) open.add(point.relative(side));
		}
		return sources;
	}

	public FluidCraftInstance build() {
		return new Craft();
	}

	private final class Craft extends FluidCraftInstance {
		private Craft() {
			super(id.toString(), duration, FluidRecipe.this.fluid);
		}

		@Override
		public boolean isValid(Level world, BlockPos pos, List<ItemEntity> items) {
			if (findInputs(items) == null) return false;
			// The pool rarely changes, and can be large.
			if (currentDuration % 10 != 0 && currentDuration + 1 < duration) return fluid.isSame(world.getFluidState(pos).getType());
			return findSources(world, pos).size() >= required;
		}

		@Override
		public void tick(Level world, BlockPos pos, List<ItemEntity> items) {
			super.tick(world, pos, items);
			if (bubbling && currentDuration % 10 == 0) world.playSound(null, pos, ModSounds.BUBBLING, SoundSource.BLOCKS, 0.7F, RandUtil.nextFloat() * 0.4F + 0.8F);
		}

		@Override
		public void finish(Level world, BlockPos pos, List<ItemEntity> items) {
			if (consume) for (BlockPos source : findSources(world, pos)) world.setBlock(source, world.getBlockState(source).getBlock().defaultBlockState().setValue(LiquidBlock.LEVEL, 1), Block.UPDATE_ALL);

			int count = 0;
			Map<ItemEntity, Integer> used = findInputs(items);
			while (used != null) {
				used.forEach((entity, amount) -> entity.setItem(entity.getItem().copyWithCount(entity.getItem().getCount() - amount)));
				count += Math.max(1, output.getCount());
				used = duration == 0 && !consume && instant ? findInputs(items) : null;
			}

			Vec3 center = Vec3.atCenterOf(pos);
			Entity made = null;
			if (block != null) world.setBlock(pos, block, Block.UPDATE_ALL);
			else while (count > 0) {
				int amount = Math.min(count, output.getMaxStackSize());
				count -= amount;
				made = new ItemEntity(world, center.x, center.y, center.z, output.copyWithCount(amount), 0, 0, 0);
				world.addFreshEntity(made);
			}
			if (explode) {
				PacketHandler.NETWORK.sendToAllAround(new PacketExplode(center, Color.CYAN, Color.BLUE, 0.9, 2, 500, 100, 50, true), new NetworkRegistry.TargetPoint(world, pos, 256));
				PosUtils.boom(world, center, made, 3, false);
			}
			if (harp) world.playSound(null, pos, ModSounds.HARP1, SoundSource.BLOCKS, 0.3F, 1.0F);
		}
	}
}

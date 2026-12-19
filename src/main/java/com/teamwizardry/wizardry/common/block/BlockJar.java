package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.common.tile.TileJar;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;

/** A placed jar, which can hold a fairy. */
public class BlockJar extends BlockModContainer {
	public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 12, 12);

	public BlockJar(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIGHT);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileJar(pos, state);
	}

	private static void update(Level world, BlockPos pos, TileJar jar) {
		jar.setChanged();
		FairyData fairy = jar.fairy;
		int light = fairy == null ? 0 : fairy.isDepressed ? 5 : (int) (5 + 10 * fairy.handler.getMana() / fairy.handler.getMaxMana());
		world.setBlockAndUpdate(pos, world.getBlockState(pos).setValue(LIGHT, Mth.clamp(light, 0, 15)));
	}

	public static void setFairy(Level world, BlockPos pos, TileJar jar, @Nullable FairyData fairy) {
		jar.fairy = fairy;
		update(world, pos, jar);
	}

	private static ItemStack toStack(@Nullable BlockEntity tile) {
		ItemStack stack = new ItemStack(ModItems.JAR_ITEM);
		if (tile instanceof TileJar jar && jar.fairy != null) {
			ItemMod.setVariant(stack, 2);
			NBTHelper.setTag(stack, "fairy", jar.fairy.serializeNBT());
		}
		return stack;
	}

	@Override
	public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		if (world.isClientSide || !(world.getBlockEntity(pos) instanceof TileJar jar)) return;
		jar.fairy = FairyData.deserialize(NBTHelper.getCompound(stack, "fairy"));
		update(world, pos, jar);
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader world, BlockPos pos, Player player) {
		return toStack(world.getBlockEntity(pos));
	}

	@Override
	protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.is(newState.getBlock()) && !world.isClientSide) popResource(world, pos, toStack(world.getBlockEntity(pos)));
		super.onRemove(state, world, pos, newState, moved);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(world.getBlockEntity(pos) instanceof TileJar jar) || jar.fairy == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		if (stack.isEmpty() && player.isShiftKeyDown()) {
			if (!world.isClientSide) {
				// The jar has to be empty first, as a full fairy blows it up.
				FairyData fairy = jar.fairy;
				setFairy(world, pos, jar, null);
				release(world, pos, fairy);
			}
		} else if (stack.is(ModItems.SKY_DUST) && !jar.fairy.isDepressed) {
			if (!world.isClientSide) {
				jar.fairy.isDepressed = true;
				stack.consume(1, player);
				update(world, pos, jar);
			}
		} else return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		return ItemInteractionResult.sidedSuccess(world.isClientSide);
	}

	private static void release(Level world, BlockPos pos, FairyData fairy) {
		Vec3 center = Vec3.atCenterOf(pos);
		if (fairy.isDepressed) {
			ItemStack stack = new ItemStack(ModItems.FAIRY_ITEM);
			NBTHelper.setCompound(stack, "fairy", fairy.serializeNBT());
			ItemEntity item = new ItemEntity(world, center.x, center.y, center.z, stack);
			item.setPickUpDelay(20);
			world.addFreshEntity(item);
			return;
		}
		EntityFairy entity = new EntityFairy(world, fairy);
		entity.setPos(center);
		world.addFreshEntity(entity);
		// A fairy that is full of mana is not happy to have been kept in a jar.
		if (fairy.handler.getMana() >= fairy.handler.getMaxMana()) {
			world.explode(entity, pos.getX(), pos.getY(), pos.getZ(), 10, Level.ExplosionInteraction.TNT);
			entity.hurt(world.damageSources().explosion(entity, entity), 5);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}

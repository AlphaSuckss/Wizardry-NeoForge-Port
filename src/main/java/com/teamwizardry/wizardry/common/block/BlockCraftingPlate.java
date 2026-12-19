package com.teamwizardry.wizardry.common.block;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.block.ICraftingPlateRecipe;
import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.api.spell.SpellBuilder;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.structure.WizardryStructure;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.common.tile.TileCraftingPlate;
import com.teamwizardry.wizardry.crafting.CraftingPlateRecipeManager;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.features.base.block.tile.BlockModContainer;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.awt.Color;

public class BlockCraftingPlate extends BlockModContainer implements IStructure {
	public static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

	public BlockCraftingPlate(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TileCraftingPlate(pos, state);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(world.getBlockEntity(pos) instanceof TileCraftingPlate plate)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (world.isClientSide) return ItemInteractionResult.SUCCESS;

		if (!testStructure(world, pos).isEmpty()) {
			if (player.isCreative() && player.isShiftKeyDown()) {
				buildStructure(world, pos);
			} else {
				plate.revealStructure = !plate.revealStructure;
				plate.markDirty();
			}
		} else if (held.is(ModItems.BOOK) && player.isCreative()) {
			return finishInstantly(held, world, pos, plate);
		} else if (!held.isEmpty()) {
			insert(held, world, pos, player, plate);
		} else {
			extract(world, pos, player, plate);
		}
		return ItemInteractionResult.SUCCESS;
	}

	/** Creative players get the spell of their book as a finished pearl. */
	private ItemInteractionResult finishInstantly(ItemStack book, Level world, BlockPos pos, TileCraftingPlate plate) {
		ListTag moduleList = NBTHelper.getList(book, NBTConstants.NBT.SPELL, Tag.TAG_STRING);
		if (moduleList == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		SpellBuilder builder = new SpellBuilder(SpellUtils.getSpellItems(SpellUtils.deserializeModuleList(moduleList)));
		ListTag list = new ListTag();
		for (SpellRing spellRing : builder.getSpell()) list.add(spellRing.serializeNBT());

		ItemStack pearl = new ItemStack(ModItems.PEARL_NACRE);
		NBTHelper.setList(pearl, NBTConstants.NBT.SPELL, list);
		NBTHelper.setBoolean(pearl, "infused", true);
		NBTHelper.setFloat(pearl, NBTConstants.NBT.RAND, world.random.nextFloat());
		plate.output.getHandler().setStackInSlot(0, pearl);
		plate.setChanged();

		PacketHandler.NETWORK.sendToAllAround(new PacketExplode(Vec3.atCenterOf(pos), Color.CYAN, Color.BLUE, 2, 2, 500, 300, 20, false), new NetworkRegistry.TargetPoint(world, pos, 256));
		world.playSound(null, pos, ModSounds.BASS_BOOM, SoundSource.BLOCKS, 1f, (float) RandUtil.nextDouble(1, 1.5));
		return ItemInteractionResult.SUCCESS;
	}

	private void insert(ItemStack held, Level world, BlockPos pos, Player player, TileCraftingPlate plate) {
		boolean recipeExists = CraftingPlateRecipeManager.doesRecipeExistForItem(held);
		ItemStack moved = held.copyWithCount(player.isShiftKeyDown() ? held.getCount() : 1);
		ItemStack left = moved.copy();
		if (!recipeExists) left = ItemHandlerHelper.insertItem(plate.realInventory.getHandler(), moved.copy(), false);
		else if (!plate.isInventoryEmpty() && !plate.hasOutput()) left = plate.input.getHandler().insertItem(0, moved.copy(), false);
		if (left.getCount() == moved.getCount()) return;

		held.shrink(moved.getCount() - left.getCount());
		plate.setChanged();
	}

	private void extract(Level world, BlockPos pos, Player player, TileCraftingPlate plate) {
		ItemStack taken = ItemStack.EMPTY;
		int slot = 0;
		if (plate.hasInput()) {
			ItemStack stack = plate.getInput();
			ICraftingPlateRecipe recipe = CraftingPlateRecipeManager.getRecipeForItem(stack);
			if (recipe != null) recipe.canceled(world, pos, stack);
			taken = plate.input.getHandler().extractItem(0, 1, false);
		} else if (plate.hasOutput()) {
			taken = plate.output.getHandler().extractItem(0, 1, false);
		} else {
			for (slot = plate.realInventory.getHandler().getSlots() - 1; slot > 0; slot--)
				if (!plate.realInventory.getHandler().getStackInSlot(slot).isEmpty()) break;
			taken = plate.realInventory.getHandler().extractItem(slot, player.isShiftKeyDown() ? 64 : 1, false);
		}
		if (taken.isEmpty()) return;
		ItemHandlerHelper.giveItemToPlayer(player, taken);
		plate.setChanged();
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public WizardryStructure getStructure() {
		return ModStructures.structureManager.getStructure(ModStructures.CRAFTING_PLATE);
	}
}

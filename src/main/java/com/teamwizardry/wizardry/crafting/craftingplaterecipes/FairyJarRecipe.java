package com.teamwizardry.wizardry.crafting.craftingplaterecipes;

import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.api.block.ICraftingPlateRecipe;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.spell.SpellBuilder;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.common.tile.TileJar;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class FairyJarRecipe implements ICraftingPlateRecipe {

	@Override
	public boolean doesRecipeExistForItem(ItemStack stack) {
		return false;
	}

	@Override
	public boolean doesRecipeExistInWorld(Level world, BlockPos pos) {
		BlockEntity tileEntity = world.getBlockEntity(pos.above());
		if (!(tileEntity instanceof TileJar)) return false;
		TileJar jar = (TileJar) tileEntity;

		return jar.fairy != null && jar.fairy.infusedSpell.isEmpty() && !jar.fairy.isDepressed;
	}

	@Override
	public void tick(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler, Function<IManaCapability, Double> consumeMana) {
		BlockEntity tileEntity = world.getBlockEntity(pos.above());
		if (!(tileEntity instanceof TileJar)) return;
		TileJar jar = (TileJar) tileEntity;

		if (jar.fairy != null
				&& jar.fairy.infusedSpell.isEmpty()
				&& !jar.fairy.isDepressed
				&& !ManaManager.isManaFull(jar.fairy.handler)) {
			ManaManager.forObject(jar.fairy.handler).addMana(consumeMana.apply(jar.fairy.handler)).close();
			jar.setChanged();
		}
	}

	@Override
	public boolean complete(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler) {
		if (!(world.getBlockEntity(pos.above()) instanceof TileJar jar) || jar.fairy == null) return false;

		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < inventoryHandler.getSlots(); i++)
			if (!inventoryHandler.getStackInSlot(i).isEmpty()) stacks.add(inventoryHandler.getStackInSlot(i));
		if (stacks.isEmpty()) return false;

		// The items stay until they are a spell.
		List<SpellRing> spell = new SpellBuilder(stacks).getSpell();
		if (spell.isEmpty()) return false;
		for (int i = 0; i < inventoryHandler.getSlots(); i++)
			if (!inventoryHandler.getStackInSlot(i).isEmpty()) inventoryHandler.setStackInSlot(i, ItemStack.EMPTY);

		jar.fairy.infusedSpell.clear();
		jar.fairy.infusedSpell.addAll(spell);
		jar.markDirty();

		PacketHandler.NETWORK.sendToAllAround(new PacketExplode(Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5), Color.CYAN, Color.BLUE, 2, 2, 500, 300, 20, true),
				new NetworkRegistry.TargetPoint(world, pos.getX(), pos.getY(), pos.getZ(), 256));

		world.playSound(null, pos, ModSounds.BASS_BOOM, SoundSource.BLOCKS, 1f, (float) RandUtil.nextDouble(1, 1.5));

		ICraftingPlateRecipe.knockAway(world, pos);
		return true;
	}

	@Override
	public boolean isDone(Level world, BlockPos pos, ItemStack stack) {
		BlockEntity tileEntity = world.getBlockEntity(pos.above());
		if (!(tileEntity instanceof TileJar)) return false;
		TileJar jar = (TileJar) tileEntity;

		return jar.fairy != null && ManaManager.isManaFull(jar.fairy.handler);
	}

	@Override
	public void canceled(Level world, BlockPos pos, ItemStack stack) {
		BlockEntity tileEntity = world.getBlockEntity(pos.above());
		if (!(tileEntity instanceof TileJar)) return;
		TileJar jar = (TileJar) tileEntity;

		if (!ManaManager.isManaFull(jar.fairy.handler)) {
			ManaManager.forObject(jar.fairy.handler).setMana(0).close();
		}
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderInput(Level world, BlockPos pos, ItemStack input, float partialTicks) {

	}

}

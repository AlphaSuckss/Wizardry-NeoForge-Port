package com.teamwizardry.wizardry.crafting.craftingplaterecipes;

import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.block.ICraftingPlateRecipe;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.item.ISpellInfusable;
import com.teamwizardry.wizardry.api.spell.SpellBuilder;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.client.Minecraft;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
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

public class PearlInfusionRecipe implements ICraftingPlateRecipe {

	@Override
	public boolean doesRecipeExistForItem(ItemStack stack) {
		return stack.getItem() instanceof ISpellInfusable;
	}

	@Override
	public boolean doesRecipeExistInWorld(Level world, BlockPos pos) {
		return false;
	}

	@Override
	public void tick(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler, Function<IManaCapability, Double> consumeMana) {
		if (!ManaManager.isManaFull(input)) {
			ManaManager.forObject(input).addMana(consumeMana.apply(ManaCapabilityProvider.getCap(input))).close();
		}
	}

	@Override
	public boolean complete(Level world, BlockPos pos, ItemStack input, ItemStackHandler inventoryHandler) {
		ArrayList<ItemStack> stacks = new ArrayList<>();

		for (int i = 0; i < inventoryHandler.getSlots(); i++) {
			if (!inventoryHandler.getStackInSlot(i).isEmpty()) {
				stacks.add(inventoryHandler.getStackInSlot(i));
				inventoryHandler.setStackInSlot(i, ItemStack.EMPTY);
			}
		}

		// Process spellData multipliers based on nacre quality
		double pearlMultiplier = 1;
		if (input.getItem() instanceof INacreProduct) {
			float purity = ((INacreProduct) input.getItem()).getQuality(input);
			if (purity >= 1f) pearlMultiplier = ConfigValues.perfectPearlMultiplier * purity;
			else if (purity <= ConfigValues.damagedPearlMultiplier)
				pearlMultiplier = ConfigValues.damagedPearlMultiplier;
			else {
				double base = purity - 1;
				pearlMultiplier = 1 - (base * base * base * base);
			}
		}

		SpellBuilder builder = new SpellBuilder(stacks, pearlMultiplier);

		ListTag list = new ListTag();
		for (SpellRing spellRing : builder.getSpell()) {
			list.add(spellRing.serializeNBT());
		}

		SpellUtils.infuseSpell(input, list);

		//markDirty();

		PacketHandler.NETWORK.sendToAllAround(new PacketExplode(Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5), Color.CYAN, Color.BLUE, 2, 2, 500, 300, 20, true),
				new NetworkRegistry.TargetPoint(world, pos.getX(), pos.getY(), pos.getZ(), 256));

		world.playSound(null, pos, ModSounds.BASS_BOOM, SoundSource.BLOCKS, 1f, (float) RandUtil.nextDouble(1, 1.5));

		ICraftingPlateRecipe.knockAway(world, pos);
		return true;
	}

	@Override
	public boolean isDone(Level world, BlockPos pos, ItemStack stack) {
		return ManaManager.isManaFull(stack);
	}

	@Override
	public void canceled(Level world, BlockPos pos, ItemStack stack) {
		ManaManager.forObject(stack).setMana(0).close();
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderInput(Level world, BlockPos pos, ItemStack input, float partialTicks) {
		GlStateManager.pushMatrix();
		GlStateManager.translate(0.5, 1, 0.5);
		GlStateManager.scale(0.4, 0.4, 0.4);
		GlStateManager.rotate((float) ((ClientTickHandler.getTicks() + partialTicks) * 10.0), 0, 1, 0);
		GlStateManager.translate(0, 0.5 + Math.sin((ClientTickHandler.getTicks() + partialTicks) / 5) / 10.0, 0);
		GlStateManager.renderItem(input, ItemDisplayContext.NONE, GlStateManager.light());
		GlStateManager.popMatrix();
	}
}

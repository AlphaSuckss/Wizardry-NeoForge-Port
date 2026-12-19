package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaData;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModDataComponents;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.base.item.IItemColorProvider;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.BiFunction;

public class ItemJar extends ItemMod implements IItemColorProvider {
	public static final int EMPTY = 0;
	public static final int JAM = 1;
	public static final int FAIRY = 2;

	public ItemJar() {
		super("jar_item", new Properties().stacksTo(1).component(ModDataComponents.MANA, ManaData.empty(1000, 1000)), "jar_empty", "jar_jam", "jar_fairy");
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return getVariant(stack) == JAM ? UseAnim.DRINK : UseAnim.NONE;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 32;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity entity) {
		if (!(entity instanceof Player player)) return stack;
		player.getFoodData().eat(4, 7);
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5f, world.random.nextFloat() * 0.1f + 0.9f);
		world.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SPARKLE, SoundSource.PLAYERS, 0.5f, world.random.nextFloat() * 0.1f + 0.9f);
		if (!world.isClientSide) player.addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 200, 1, true, false));
		return ItemUtils.createFilledResult(stack, player, new ItemStack(this));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		Player player = context.getPlayer();
		if (getVariant(stack) == JAM || player == null) return InteractionResult.PASS;
		Level world = context.getLevel();
		BlockPlaceContext placement = new BlockPlaceContext(context);
		BlockPos pos = placement.getClickedPos();
		if (!placement.canPlace() || !player.mayUseItemAt(pos, context.getClickedFace(), stack)) return InteractionResult.PASS;
		BlockState state = ModBlocks.JAR.defaultBlockState();
		if (!world.isUnobstructed(state, pos, CollisionContext.of(player))) return InteractionResult.PASS;

		world.setBlock(pos, state, 11);
		ModBlocks.JAR.setPlacedBy(world, pos, state, player, stack);
		world.playSound(player, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1, 1);
		stack.consume(1, player);
		return InteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		if (getVariant(player.getItemInHand(hand)) == JAM) return ItemUtils.startUsingInstantly(world, player, hand);
		return InteractionResultHolder.pass(player.getItemInHand(hand));
	}

	@Override
	public BiFunction<ItemStack, Integer, Integer> getItemColorFunction() {
		return (stack, tintIndex) -> {
			if (tintIndex != 0 || getVariant(stack) == EMPTY) return 0xFFFFFF;
			int color = getVariant(stack) == JAM ? NBTHelper.getInt(stack, NBTConstants.NBT.FAIRY_COLOR, 0xFFFFFF) : NBTHelper.getInteger(NBTHelper.getCompound(stack, "fairy"), "primary_color", 0xFFFFFF);
			return 0xFF000000 | color;
		};
	}

	/** How the fairy in the jar is doing, or null for a calm one or none. */
	@Nullable
	private static String mood(ItemStack stack) {
		FairyData fairy = getVariant(stack) == FAIRY ? FairyData.deserialize(NBTHelper.getCompound(stack, "fairy")) : null;
		if (fairy == null) return null;
		if (fairy.isDepressed) return "dulled";
		double mana = ManaManager.getMana(fairy.handler) / ManaManager.getMaxMana(fairy.handler);
		return mana >= 1 ? "overloaded" : mana >= 0.75 ? "very_excited" : mana >= 0.5 ? "moderately_excited" : mana > 0.25 ? "barely_excited" : null;
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		String mood = mood(stack);
		return mood == null ? null : LibrarianLib.PROXY.translate("item.wizardry.fairy_jar." + mood + ".name").trim();
	}

	@Override
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		String mood = mood(stack);
		if (mood == null) super.addInformation(stack, world, tooltip, flag);
		else tooltip.add(LibrarianLib.PROXY.translate("item.wizardry.fairy_jar." + mood + ".info").trim());
	}

	/** The jar without its fairy is a plain jar, so only show useful ones. */
	@Override
	public void getSubItems(List<ItemStack> stacks) {
		stacks.add(stack(this, 1, EMPTY));
		stacks.add(stack(this, 1, JAM));
	}
}

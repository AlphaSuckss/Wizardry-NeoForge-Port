package com.teamwizardry.wizardry.lib.features.base.item;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModDataComponents;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.utilities.client.TooltipHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Base of Wizardry's items. Keeps the item hooks the spell items were written against, and the
 * variants that used to be item damage (now the {@code wizardry:variant} data component).
 */
public class ItemMod extends Item {
	private final String name;
	private final String[] variants;

	/** @param variants translation and model names by variant number, when the item has more than one */
	public ItemMod(String name, Properties properties, String... variants) {
		super(variants.length > 0 ? properties.component(ModDataComponents.VARIANT, 0) : properties);
		this.name = name;
		this.variants = variants;
	}

	public final String getName() {
		return name;
	}

	public final String[] getVariants() {
		return variants;
	}

	// Variants

	public static int getVariant(ItemStack stack) {
		return stack.getOrDefault(ModDataComponents.VARIANT, 0);
	}

	public static ItemStack setVariant(ItemStack stack, int variant) {
		if (variant == 0 && !stack.getPrototype().has(ModDataComponents.VARIANT)) stack.remove(ModDataComponents.VARIANT);
		else stack.set(ModDataComponents.VARIANT, variant);
		return stack;
	}

	public static ItemStack stack(ItemLike item, int count, int variant) {
		return setVariant(new ItemStack(item, count), variant);
	}

	// Hooks

	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ) {
		return InteractionResult.PASS;
	}

	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		return InteractionResultHolder.pass(player.getItemInHand(hand));
	}

	public boolean itemInteractionForEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		return false;
	}

	public void onUsingTick(ItemStack stack, LivingEntity entity, int remaining) {
	}

	public void onUpdate(ItemStack stack, Level world, @Nullable Entity entity, int slot, boolean selected) {
	}

	/** @return the translated name, or null for the usual one */
	@Nullable
	public String getItemStackDisplayName(ItemStack stack) {
		return null;
	}

	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		String key = getDescriptionId(stack) + ".desc";
		String used = LibrarianLib.PROXY.canTranslate(key) ? key : key + "0";
		if (!LibrarianLib.PROXY.canTranslate(used)) return;
		TooltipHelper.addToTooltip(tooltip, used);
		for (int i = 1; LibrarianLib.PROXY.canTranslate(key + i); i++) TooltipHelper.addToTooltip(tooltip, key + i);
	}

	public void getSubItems(List<ItemStack> stacks) {
		for (int i = 0; i < Math.max(1, variants.length); i++) stacks.add(stack(this, 1, i));
	}

	// Vanilla

	@Override
	public String getDescriptionId(ItemStack stack) {
		int variant = getVariant(stack);
		return variants.length > 0 ? "item." + Wizardry.MODID + "." + variants[Math.min(variant, variants.length - 1)] : getDescriptionId();
	}

	@Override
	public Component getName(ItemStack stack) {
		String custom = getItemStackDisplayName(stack);
		return custom != null ? Component.literal(custom) : super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		if (FMLEnvironment.dist != Dist.CLIENT) return;
		List<String> lines = new ArrayList<>();
		addInformation(stack, context.level(), lines, flag);
		for (String line : lines) tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() == null) return InteractionResult.PASS;
		BlockPos pos = context.getClickedPos();
		Vec3 hit = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
		return onItemUse(context.getPlayer(), context.getLevel(), pos, context.getHand(), context.getClickedFace(), (float) hit.x, (float) hit.y, (float) hit.z);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
		return onItemRightClick(world, player, hand);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		return itemInteractionForEntity(stack, player, target, hand) ? InteractionResult.sidedSuccess(player.level().isClientSide) : InteractionResult.PASS;
	}

	@Override
	public void onUseTick(Level world, LivingEntity entity, ItemStack stack, int remaining) {
		onUsingTick(stack, entity, remaining);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {
		onUpdate(stack, world, entity, slot, selected);
	}

	/** Changing an item's data must not make the held item bob or restart its use. */
	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || !oldStack.is(newStack.getItem());
	}

	@Override
	public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
		return oldStack.is(newStack.getItem());
	}
}

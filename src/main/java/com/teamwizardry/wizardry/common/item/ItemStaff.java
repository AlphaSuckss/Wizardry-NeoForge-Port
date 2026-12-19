package com.teamwizardry.wizardry.common.item;

import net.minecraft.core.component.DataComponents;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.ICooldownSpellCaster;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.item.ISpellCaster;
import com.teamwizardry.wizardry.api.item.SpellTooltip;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.api.spell.IBlockSelectable;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.common.module.defaults.IModuleOverrides;
import com.teamwizardry.wizardry.common.potion.PotionTimeSlow;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.property.Properties;

import javax.annotation.Nullable;
import java.util.List;

/** Casts the spell of the pearl set in it (variant 1). Needs a halo. */
public class ItemStaff extends ItemMod implements INacreProduct.INacreDecayProduct, ICooldownSpellCaster, IPearlSwappable, ISpellCaster {
	private static final int USE_DURATION = 72000;

	public ItemStaff() {
		super("staff", new Properties().stacksTo(1).rarity(Rarity.UNCOMMON), "staff", "staff_pearl");
	}

	@Override
	public ItemStack swapPearl(ItemStack pearlHolder, ItemStack pearl) {
		ItemStack extracted = ItemStack.EMPTY;
		if (getVariant(pearlHolder) == 1) {
			extracted = new ItemStack(ModItems.PEARL_NACRE);
			SpellUtils.copySpell(pearlHolder, extracted);
			SpellUtils.uninfuseSpell(pearlHolder);
			pearlHolder.remove(DataComponents.CUSTOM_NAME);
		}
		SpellUtils.copySpell(pearl, pearlHolder);
		setVariant(pearlHolder, 1);
		return extracted;
	}

	private static boolean hasHalo(Player player) {
		return BaublesSupport.hasHalo(player);
	}

	private boolean canCast(Level world, Player player, ItemStack stack) {
		return getVariant(stack) == 1 && hasHalo(player) && !isCoolingDown(world, stack) && PotionTimeSlow.timeScale(player) != 0;
	}

	private void cast(Level world, Player player, InteractionHand hand, ItemStack stack, SpellData spell) {
		SpellUtils.runSpell(world, stack, spell);
		setCooldown(world, player, hand, stack, spell);
	}

	@Override
	public boolean itemInteractionForEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		// Creative players are handed a copy of the stack here, which would lose the cooldown.
		ItemStack held = player.getItemInHand(hand);
		if (player.isShiftKeyDown() || !canCast(player.level(), player, held) || requiresBowAction(held)) return false;
		SpellData spell = new SpellData();
		spell.processEntity(player, true);
		spell.processEntity(target, false);
		cast(player.level(), player, hand, held, spell);
		return true;
	}

	/** Sneak clicking a block picks it for spells that place or replace blocks. */
	private static boolean selectBlock(ItemStack stack, Player player, InteractionHand hand, BlockPos pos) {
		if (!player.isShiftKeyDown() || player.level().isEmptyBlock(pos)) return false;
		for (SpellRing ring : SpellUtils.getAllSpellRings(stack)) {
			if (ring.getModule() == null || !(ring.getModule().getModuleClass() instanceof IBlockSelectable)) continue;
			NBTHelper.setCompound(stack, "selected", NbtUtils.writeBlockState(player.level().getBlockState(pos)));
			player.stopUsingItem();
			player.swing(hand);
			return true;
		}
		return false;
	}

	@Override
	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction side, float hitX, float hitY, float hitZ) {
		ItemStack stack = player.getItemInHand(hand);
		if (selectBlock(stack, player, hand, pos)) return InteractionResult.SUCCESS;
		if (player.isShiftKeyDown() || !canCast(world, player, stack) || requiresBowAction(stack)) return InteractionResult.PASS;
		SpellData spell = new SpellData();
		spell.processEntity(player, true);
		spell.processBlock(pos, side, Vec3.atCenterOf(pos));
		cast(world, player, hand, stack, spell);
		return InteractionResult.CONSUME;
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
		if (!canCast(world, player, stack)) return InteractionResultHolder.fail(stack);
		if (requiresBowAction(stack)) {
			player.startUsingItem(hand);
		} else {
			SpellData spell = new SpellData();
			spell.processEntity(player, true);
			cast(world, player, hand, stack, spell);
		}
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION;
	}

	@Override
	public void onUsingTick(ItemStack stack, LivingEntity entity, int remaining) {
		if (!(entity instanceof Player player) || isCoolingDown(entity.level(), stack)) return;
		if (player.isShiftKeyDown() && player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
				&& selectBlock(stack, player, player.getUsedItemHand(), hit.getBlockPos())) return;

		boolean continuous = isContinuousSpell(stack);
		if (!continuous && USE_DURATION - remaining < getChargeupTime(stack)) return;
		SpellData spell = new SpellData();
		spell.processEntity(player, true);
		if (continuous) SpellUtils.runSpell(player.level(), stack, spell);
		else cast(player.level(), player, player.getUsedItemHand(), stack, spell);
	}

	@Override
	public void onUpdate(ItemStack stack, Level world, @Nullable Entity entity, int slot, boolean selected) {
		colorableOnUpdate(stack, world);
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		colorableOnEntityItemUpdate(entity);
		return false;
	}

	@Nullable
	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		return SpellTooltip.name(stack);
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void addInformation(ItemStack stack, @Nullable Level world, List<String> tooltip, TooltipFlag flag) {
		if (getVariant(stack) == 1) SpellTooltip.add(stack, this, tooltip);
	}

	@Override
	public void getSubItems(List<ItemStack> stacks) {
		stacks.add(new ItemStack(this));
	}

	private static boolean requiresBowAction(ItemStack stack) {
		for (SpellRing ring : SpellUtils.getAllSpellRings(stack)) if (ring.isContinuous() || ring.getChargeUpTime() > 0) return true;
		return false;
	}

	private static boolean isContinuousSpell(ItemStack stack) {
		for (SpellRing ring : SpellUtils.getAllSpellRings(stack)) if (ring.isContinuous()) return true;
		return false;
	}

	private static int getChargeupTime(ItemStack stack) {
		int longest = 0;
		for (SpellRing ring : SpellUtils.getAllSpellRings(stack)) {
			if (ring.isContinuous()) return USE_DURATION;
			longest = Math.max(longest, ring.getChargeUpTime());
			longest = ring.getOverrideHandler().getConsumerInterface(IModuleOverrides.class).modifyChargeupTime(longest);
		}
		return longest;
	}
}

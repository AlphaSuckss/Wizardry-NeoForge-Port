package com.teamwizardry.wizardry.common.entity;

import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItem;
import com.teamwizardry.wizardry.api.item.halo.HaloInfusionItemRegistry;
import com.teamwizardry.wizardry.common.tile.TileHaloInfuser;
import com.teamwizardry.wizardry.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** A slot that floats around a halo altar. The altar keeps what is in it. */
public class EntityHaloInfusionItem extends Entity {
	private static final EntityDataAccessor<BlockPos> ALTAR = SynchedEntityData.defineId(EntityHaloInfusionItem.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<String> ITEM = SynchedEntityData.defineId(EntityHaloInfusionItem.class, EntityDataSerializers.STRING);
	private int slot;

	public EntityHaloInfusionItem(EntityType<? extends EntityHaloInfusionItem> type, Level level) {
		super(type, level);
	}

	public EntityHaloInfusionItem(Level level, BlockPos altar, int slot) {
		this(ModEntities.HALO_INFUSION_ITEM, level);
		this.slot = slot;
		entityData.set(ALTAR, altar);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ALTAR, BlockPos.ZERO);
		builder.define(ITEM, HaloInfusionItemRegistry.EMPTY.getNbtName());
	}

	public int getSlot() {
		return slot;
	}

	@Nullable
	public TileHaloInfuser getAltar() {
		return level().getBlockEntity(entityData.get(ALTAR)) instanceof TileHaloInfuser altar ? altar : null;
	}

	public HaloInfusionItem getHaloInfusionItem() {
		return HaloInfusionItemRegistry.getItemFromName(entityData.get(ITEM));
	}

	public void setHaloInfusionItem(HaloInfusionItem item) {
		entityData.set(ITEM, item.getNbtName());
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && getAltar() == null) discard();
	}

	@Override
	public boolean isPickable() {
		return getAltar() != null && !getAltar().getHalo().isEmpty();
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		TileHaloInfuser altar = getAltar();
		if (altar == null || altar.getHalo().isEmpty()) return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		HaloInfusionItem current = getHaloInfusionItem();
		if (held.isEmpty()) {
			if (current.getStack().isEmpty() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			if (!level().isClientSide) {
				player.setItemInHand(hand, current.getStack().copy());
				altar.setSlot(slot, HaloInfusionItemRegistry.EMPTY);
			}
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		if (!current.getStack().isEmpty() || !HaloInfusionItemRegistry.isHaloInfusionItem(held)) return InteractionResult.PASS;
		if (!level().isClientSide) {
			HaloInfusionItem infusion = HaloInfusionItemRegistry.getInfusionItemFromStack(held);
			altar.setSlot(slot, infusion);
			// Taking it out gives the whole stack back.
			held.consume(infusion.getStack().getCount(), player);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
	}
}

package com.teamwizardry.wizardry.init;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.block.TileManaNode;
import com.teamwizardry.wizardry.api.capability.player.mana.CustomManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.capability.player.miscdata.DefaultMiscCapability;
import com.teamwizardry.wizardry.api.capability.player.miscdata.IMiscCapability;
import com.teamwizardry.wizardry.api.capability.world.StandardWizardryWorld;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorld;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.function.Function;

/** Data stored on players and worlds. */
@EventBusSubscriber(modid = Wizardry.MODID)
public final class ModCapabilities {
	public static final AttachmentType<IManaCapability> MANA = create(holder -> new CustomManaCapability());
	public static final AttachmentType<IMiscCapability> MISC = create(holder -> new DefaultMiscCapability());
	public static final AttachmentType<WizardryWorld> WORLD = create(holder -> new StandardWizardryWorld((Level) holder));

	private ModCapabilities() {
	}

	private static <T extends NBTSerializable<CompoundTag>> AttachmentType<T> create(Function<IAttachmentHolder, T> factory) {
		return AttachmentType.builder(factory).serialize(new IAttachmentSerializer<CompoundTag, T>() {
			@Override
			public T read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
				T value = factory.apply(holder);
				value.deserializeNBT(tag);
				return value;
			}

			@Override
			public CompoundTag write(T value, HolderLookup.Provider provider) {
				return value.serializeNBT();
			}
		}).build();
	}

	public static void register(RegisterEvent event) {
		event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper -> {
			helper.register(Wizardry.location("mana"), MANA);
			helper.register(Wizardry.location("misc"), MISC);
			helper.register(Wizardry.location("world"), WORLD);
		});
	}

	public static void registerBlocks(RegisterCapabilitiesEvent event) {
		for (BlockEntityType<? extends TileManaNode> type : List.of(ModTiles.CRAFTING_PLATE, ModTiles.MANA_BATTERY, ModTiles.ORB_HOLDER))
			event.registerBlockEntity(ManaCapabilityProvider.BLOCK, type, (tile, side) -> tile.getWizardryCap());
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModTiles.CRAFTING_PLATE, (tile, side) -> tile.automation);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModTiles.ORB_HOLDER, (tile, side) -> tile.inventory.getHandler());
	}

	@SubscribeEvent
	public static void onTick(PlayerTickEvent.Post event) {
		if (!event.getEntity().level().isClientSide && event.getEntity().getExistingDataOrNull(MANA) instanceof CustomManaCapability mana) mana.flush(event.getEntity());
	}

	private static void sync(Player player) {
		if (player.level().isClientSide) return;
		player.getData(MANA).dataChanged(player);
		player.getData(MISC).dataChanged(player);
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		sync(event.getEntity());
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		sync(event.getEntity());
	}

	@SubscribeEvent
	public static void onDimChange(PlayerEvent.PlayerChangedDimensionEvent event) {
		sync(event.getEntity());
	}
}

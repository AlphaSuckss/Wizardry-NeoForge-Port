package com.teamwizardry.wizardry.lib.features.helpers;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;

/** Finds the registries for code that has no world at hand, such as item stacks stored in NBT. */
public final class RegistryHelper {
	private RegistryHelper() {
	}

	public static HolderLookup.Provider provider() {
		// The server that runs inside a client has registries of its own.
		if (FMLEnvironment.dist == Dist.CLIENT && ClientAccess.isClientThread()) {
			HolderLookup.Provider client = ClientAccess.provider();
			if (client != null) return client;
		}
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server != null) return server.registryAccess();
		if (FMLEnvironment.dist == Dist.CLIENT) {
			HolderLookup.Provider client = ClientAccess.provider();
			if (client != null) return client;
		}
		return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
	}

	public static Tag writeStack(ItemStack stack) {
		return stack.saveOptional(provider());
	}

	public static ItemStack readStack(CompoundTag tag) {
		return ItemStack.parseOptional(provider(), tag);
	}

	private static final class ClientAccess {
		private static boolean isClientThread() {
			return Minecraft.getInstance() != null && Minecraft.getInstance().isSameThread();
		}

		@Nullable
		private static HolderLookup.Provider provider() {
			Minecraft mc = Minecraft.getInstance();
			return mc == null || mc.level == null ? null : mc.level.registryAccess();
		}
	}
}

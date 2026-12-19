package com.teamwizardry.wizardry.crafting;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.crafting.burnable.FireRecipe;
import com.teamwizardry.wizardry.crafting.burnable.FireRecipes;
import com.teamwizardry.wizardry.crafting.mana.FluidRecipe;
import com.teamwizardry.wizardry.crafting.mana.ManaRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The fire and fluid recipes of the server, for recipe viewers on the client.
 * They arrive before the vanilla recipes do, which is when JEI starts.
 */
public record SyncedRecipes(List<Fire> fire, List<FluidRecipe> fluid) implements CustomPacketPayload {
	public record Fire(Ingredient input, ItemStack output) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Fire> CODEC = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, Fire::input, ItemStack.STREAM_CODEC, Fire::output, Fire::new);
	}

	private static final Type<SyncedRecipes> TYPE = new Type<>(Wizardry.location("recipes"));
	private static final StreamCodec<RegistryFriendlyByteBuf, SyncedRecipes> CODEC = StreamCodec.composite(
			Fire.CODEC.apply(ByteBufCodecs.list()), SyncedRecipes::fire, FluidRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncedRecipes::fluid, SyncedRecipes::new);

	/** What the server sent last. Only used on the client. */
	private static volatile SyncedRecipes received = new SyncedRecipes(List.of(), List.of());

	public static SyncedRecipes get() {
		return received;
	}

	@Override
	public Type<SyncedRecipes> type() {
		return TYPE;
	}

	@EventBusSubscriber(modid = Wizardry.MODID, bus = EventBusSubscriber.Bus.MOD)
	public static final class Registration {
		@SubscribeEvent
		public static void register(RegisterPayloadHandlersEvent event) {
			event.registrar("1").playToClient(TYPE, CODEC, (recipes, context) -> received = recipes);
		}
	}

	@EventBusSubscriber(modid = Wizardry.MODID)
	public static final class Sender {
		@SubscribeEvent
		public static void sync(OnDatapackSyncEvent event) {
			List<Fire> fire = new ArrayList<>();
			for (var entry : FireRecipes.RECIPES.entrySet()) {
				FireRecipe recipe = entry.getValue();
				fire.add(new Fire(entry.getKey(), recipe.getOutput()));
			}
			SyncedRecipes recipes = new SyncedRecipes(fire, List.copyOf(ManaRecipes.RECIPES));
			event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, recipes));
		}
	}
}

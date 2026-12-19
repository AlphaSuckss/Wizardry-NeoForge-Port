package com.teamwizardry.wizardry.lib.features.network;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.lang.reflect.Constructor;
import com.mojang.datafixers.types.Type;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.features.saving.AbstractSaveHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashMap;
import java.util.Map;

public final class PacketHandler {
	public static final Network NETWORK = new Network();

	private static final Map<String, Constructor<? extends PacketBase>> TO_CLIENT = new HashMap<>();
	private static final Map<String, Constructor<? extends PacketBase>> TO_SERVER = new HashMap<>();
	private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

	private PacketHandler() {
	}

	/** @param side the side that handles the packet */
	public static void register(Class<? extends PacketBase> type, MessageContext.Side side) {
		try {
			(side.isServer() ? TO_SERVER : TO_CLIENT).put(type.getSimpleName(), type.getConstructor());
		} catch (NoSuchMethodException e) {
			throw new IllegalArgumentException(type + " needs a public constructor without parameters", e);
		}
	}

	public static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		registrar.playToClient(ToClient.TYPE, ToClient.CODEC, (payload, context) -> handle(TO_CLIENT, payload.name, payload.data, MessageContext.Side.CLIENT, context));
		registrar.playToServer(ToServer.TYPE, ToServer.CODEC, (payload, context) -> handle(TO_SERVER, payload.name, payload.data, MessageContext.Side.SERVER, context));
	}

	private static void handle(Map<String, Constructor<? extends PacketBase>> types, String name, CompoundTag data, MessageContext.Side side, IPayloadContext context) {
		Constructor<? extends PacketBase> type = types.get(name);
		if (type == null) {
			Wizardry.LOGGER.debug("Ignored unknown packet {}", name);
			return;
		}
		try {
			PacketBase packet = type.newInstance();
			AbstractSaveHandler.readAutoNBT(packet, data, true);
			packet.handle(new MessageContext(side, context.player()));
		} catch (Exception e) {
			// Only once, or a modified client could fill the log of a server.
			if (FAILED.add(name)) Wizardry.LOGGER.error("Could not handle packet {}", name, e);
		}
	}

	private record ToClient(String name, CompoundTag data) implements CustomPacketPayload {
		private static final Type<ToClient> TYPE = new Type<>(Wizardry.location("to_client"));
		private static final StreamCodec<ByteBuf, ToClient> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ToClient::name, ByteBufCodecs.TRUSTED_COMPOUND_TAG, ToClient::data, ToClient::new);

		private static ToClient of(PacketBase packet) {
			return new ToClient(packet.getClass().getSimpleName(), AbstractSaveHandler.writeAutoNBT(packet, true));
		}

		@Override
		public Type<ToClient> type() {
			return TYPE;
		}
	}

	private record ToServer(String name, CompoundTag data) implements CustomPacketPayload {
		private static final Type<ToServer> TYPE = new Type<>(Wizardry.location("to_server"));
		private static final StreamCodec<ByteBuf, ToServer> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ToServer::name, ByteBufCodecs.COMPOUND_TAG, ToServer::data, ToServer::new);

		@Override
		public Type<ToServer> type() {
			return TYPE;
		}
	}

	public static final class Network {
		public void sendToServer(PacketBase packet) {
			PacketDistributor.sendToServer(new ToServer(packet.getClass().getSimpleName(), AbstractSaveHandler.writeAutoNBT(packet, true)));
		}

		public void sendTo(PacketBase packet, ServerPlayer player) {
			// Players being created, and fake players, have no connection yet.
			if (player.connection != null) PacketDistributor.sendToPlayer(player, ToClient.of(packet));
		}

		public void sendToAll(PacketBase packet) {
			PacketDistributor.sendToAllPlayers(ToClient.of(packet));
		}

		public void sendToDimension(PacketBase packet, Level level) {
			if (level instanceof ServerLevel server) PacketDistributor.sendToPlayersInDimension(server, ToClient.of(packet));
		}

		public boolean isAnyoneAround(Level level, Vec3 pos, double range) {
			for (Player player : level.players()) if (player.distanceToSqr(pos) < range * range) return true;
			return false;
		}

		public void sendToAllAround(PacketBase packet, NetworkRegistry.TargetPoint point) {
			if (point.level() instanceof ServerLevel server)
				PacketDistributor.sendToPlayersNear(server, null, point.x(), point.y(), point.z(), point.range(), ToClient.of(packet));
		}
	}
}

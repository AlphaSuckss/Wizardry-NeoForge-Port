package com.teamwizardry.wizardry.lib.features.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Who received a packet. */
public final class MessageContext {
	public final Side side;
	private final Player player;

	MessageContext(Side side, Player player) {
		this.side = side;
		this.player = player;
	}

	public ServerHandler getServerHandler() {
		return new ServerHandler((ServerPlayer) player);
	}

	public record ServerHandler(ServerPlayer player) {
	}

	public enum Side {
		CLIENT, SERVER;

		public boolean isServer() {
			return this == SERVER;
		}

		public boolean isClient() {
			return this == CLIENT;
		}
	}
}

package com.teamwizardry.wizardry.lib.core;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.loading.FMLEnvironment;

import javax.annotation.Nullable;
import java.io.InputStream;

/** The small part of LibrarianLib's core that Wizardry uses. */
public final class LibrarianLib {
	public static final Proxy PROXY = new Proxy();
	public static final boolean DEV_ENVIRONMENT = !FMLEnvironment.production;

	private LibrarianLib() {
	}

	public static final class Proxy {
		public String translate(String key, Object... args) {
			return Component.translatable(key, args).getString();
		}

		public boolean canTranslate(String key) {
			return Language.getInstance().has(key);
		}

		/** Only call on the client. */
		public Player getClientPlayer() {
			return ClientAccess.player();
		}

		@Nullable
		public InputStream getResource(String modId, String path) {
			return Wizardry.class.getResourceAsStream("/assets/" + modId + "/" + path);
		}
	}

	private static final class ClientAccess {
		private static Player player() {
			return Minecraft.getInstance().player;
		}
	}
}

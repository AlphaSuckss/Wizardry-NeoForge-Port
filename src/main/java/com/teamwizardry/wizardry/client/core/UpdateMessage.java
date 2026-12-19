package com.teamwizardry.wizardry.client.core;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ClientConfigValues;
import com.teamwizardry.wizardry.api.util.RandUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.VersionChecker;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforgespi.language.IModInfo;

import java.util.Map;

/**
 * Says in chat, once per start of the game, that there is a newer version. NeoForge does the checking:
 * it reads the address in neoforge.mods.toml, which comes from update_json_url in gradle.properties.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class UpdateMessage {
	private static final int JOKES = 8;
	private static boolean done;

	private UpdateMessage() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Player player = Minecraft.getInstance().player;
		if (done || player == null) return;
		IModInfo mod = ModList.get().getModContainerById(Wizardry.MODID).orElseThrow().getModInfo();
		VersionChecker.CheckResult result = VersionChecker.getResult(mod);
		if (result.status() == VersionChecker.Status.PENDING && mod.getUpdateURL().isPresent()) return;
		done = true;
		if (ClientConfigValues.versionCheckerEnabled && result.status().shouldDraw() && result.target() != null) show(player, mod, result);
	}

	private static void show(Player player, IModInfo mod, VersionChecker.CheckResult result) {
		String joke = "wizardry.update" + RandUtil.nextInt(JOKES);
		if (I18n.exists(joke)) player.sendSystemMessage(Component.translatable(joke).withStyle(ChatFormatting.YELLOW));
		player.sendSystemMessage(Component.translatable("wizardry.misc.update_checker0").withStyle(ChatFormatting.GREEN));
		player.sendSystemMessage(line("wizardry.misc.update_checker1", mod.getVersion().toString(), ChatFormatting.RED));
		player.sendSystemMessage(line("wizardry.misc.update_checker2", result.target().toString(), ChatFormatting.YELLOW));
		if (result.url() == null) return;

		StringBuilder changes = new StringBuilder();
		for (Map.Entry<?, String> change : result.changes().entrySet()) changes.append(changes.isEmpty() ? "" : "\n\n").append(change.getKey()).append("\n").append(change.getValue());
		player.sendSystemMessage(Component.literal("[").withStyle(ChatFormatting.GREEN)
				.append(Component.translatable("wizardry.misc.update_link").withStyle(ChatFormatting.GRAY))
				.append("]")
				.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(changes.toString())))
						.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, result.url()))));
	}

	private static MutableComponent line(String key, String version, ChatFormatting color) {
		return Component.translatable(key).withStyle(ChatFormatting.GREEN).append(" ").append(Component.literal(version).withStyle(color));
	}
}

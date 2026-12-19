package com.teamwizardry.wizardry.client.core.renderer;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.sprite.Sprite;
import com.teamwizardry.wizardry.lib.features.sprite.Texture;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** The mana and burnout bars next to the hotbar. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class HudRenderer {
	private static final Texture HUD = new Texture(Wizardry.location("textures/gui/hud.png"), 256, 256);
	private static final int WIDTH = 101;
	private static final int HEIGHT = 5;

	private HudRenderer() {
	}

	@SubscribeEvent
	public static void renderHud(RenderGuiLayerEvent.Post event) {
		if (!event.getName().equals(VanillaGuiLayers.EXPERIENCE_BAR)) return;
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.options.hideGui || player.isSpectator()) return;
		if (!BaublesSupport.hasHalo(player)) return;

		GuiGraphics graphics = event.getGuiGraphics();
		int side = mc.options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;
		if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) side = -side;
		int x = graphics.guiWidth() / 2 - 50 + 155 * side;
		int y = graphics.guiHeight() - 17;
		graphics.flush();
		GlStateManager.within(graphics.pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT, () -> {
			GlStateManager.enableBlend();
			try (ManaManager.CapManagerBuilder manager = ManaManager.forObject(player)) {
				bar(x, y, 0, manager.getMana(), manager.getMaxMana());
				bar(x, y + 6, 10, manager.getBurnout(), manager.getMaxBurnout());
			}
		});
	}

	private static void bar(int x, int y, int v, double amount, double max) {
		int length = max <= 0 ? 0 : Mth.clamp((int) (amount * WIDTH / max), 0, WIDTH);
		Sprite empty = HUD.getSprite(0, v, WIDTH, HEIGHT);
		empty.bind();
		empty.draw(0, x, y, WIDTH, HEIGHT);
		if (length > 0) HUD.getSprite(0, v + HEIGHT, length, HEIGHT).draw(0, x, y, length, HEIGHT);
	}
}

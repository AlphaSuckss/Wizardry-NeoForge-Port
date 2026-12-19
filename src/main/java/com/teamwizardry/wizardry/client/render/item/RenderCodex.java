package com.teamwizardry.wizardry.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.client.gui.book.GuiBook;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.sprite.Sprite;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.component.CustomData;

/** The guide book as an open 3D book in first person. It shows the spell it remembers. */
@EventBusSubscriber(value = Dist.CLIENT, modid = Wizardry.MODID)
public final class RenderCodex {
	private static final ResourceLocation TEXTURE = Wizardry.location("textures/model/book.png");
	private static final Sprite ARROW = new Sprite(Wizardry.location("textures/gui/arrow.png"));
	private static final Style SMALL = Style.EMPTY.withFont(Minecraft.UNIFORM_FONT);
	private static final int LINES_PER_PAGE = 16;
	private static final int ITEMS_PER_PAGE = 27;
	@Nullable
	private static BookModel model;
	/** How far the book in each hand is open, and was a tick ago. */
	private static final float[] OPEN = new float[2];
	private static final float[] LAST_OPEN = new float[2];

	/** What the pages show. */
	private record Page(List<FormattedCharSequence> lines, List<ItemStack> items) {
	}

	/** The data of a stack is never changed, only replaced, so it is read once. The keys are compared by identity. */
	private static final Map<CustomData, Page> PAGES = new MapMaker().weakKeys().makeMap();
	private static Language language;

	private static Page getPage(ItemStack stack) {
		if (language != Language.getInstance()) {
			language = Language.getInstance();
			PAGES.clear();
		}
		return PAGES.computeIfAbsent(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY), key -> new Page(
				getSpellStructureLines(stack).stream().map(line -> Component.literal(line).withStyle(SMALL).getVisualOrderText()).toList(), getSpellInventory(stack)));
	}

	private RenderCodex() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		for (InteractionHand hand : InteractionHand.values()) {
			int i = hand.ordinal();
			LAST_OPEN[i] = OPEN[i];
			ItemStack stack = mc.player.getItemInHand(hand);
			boolean spell = stack.is(ModItems.BOOK) && NBTHelper.getBoolean(stack, "has_spell", false);
			float target = spell || mc.screen instanceof GuiBook ? 10 : 0;
			OPEN[i] += (target - OPEN[i]) * 0.2f;
			if (Math.abs(target - OPEN[i]) < 0.01) OPEN[i] = target;
		}
	}

	@SubscribeEvent
	public static void renderItem(RenderHandEvent event) {
		ItemStack stack = event.getItemStack();
		LocalPlayer player = Minecraft.getInstance().player;
		if (!stack.is(ModItems.BOOK) || player == null || player.isInvisible()) return;
		event.setCanceled(true);
		boolean right = (event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite()) == HumanoidArm.RIGHT;
		GlStateManager.within(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), () -> draw(stack, event.getHand().ordinal(), right, event.getSwingProgress(), event.getEquipProgress(), event.getPartialTick()));
	}

	private static void draw(ItemStack stack, int hand, boolean right, float swing, float equip, float partialTicks) {
		int i = right ? 1 : -1;
		GlStateManager.translate(i * -0.4F * Mth.sin(Mth.sqrt(swing) * Mth.PI), 0.2F * Mth.sin(Mth.sqrt(swing) * Mth.TWO_PI), -0.2F * Mth.sin(swing * Mth.PI));
		GlStateManager.translate(i * 0.56F, -0.44F + equip * -0.8F, -0.72F);

		GlStateManager.translate(right ? 0.2F : 0.52F, -0.125F, right ? 0.6F : 0.25F);
		GlStateManager.rotate(right ? 60F : 120F, 0F, 1F, 0F);
		GlStateManager.rotate(30F, 0F, 0F, -1F);
		GlStateManager.rotate(i * (45.0F + Mth.sin(swing * swing * Mth.PI) * -20.0F), 0.0F, 1.0F, 0.0F);
		float swinging = Mth.sin(Mth.sqrt(swing) * Mth.PI);
		GlStateManager.rotate(i * swinging * -20.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.rotate(swinging * -80.0F, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(i * -45.0F, 0.0F, 1.0F, 0.0F);

		float opening = Mth.lerp(partialTicks, LAST_OPEN[hand], OPEN[hand]);
		float time = ClientTickHandler.getTicks() + partialTicks;
		GlStateManager.translate(
				0.3F + 0.02F * opening + opening / 50F + (10 - opening) / 50F + (right ? -0.1F : 0),
				0.475F + 0.01F * opening + (right ? 0 : 0.02F) + (10 - opening) / 100F,
				-0.2F - (right ? 0.035F : 0.01F) * opening + i * opening / 50F + (right ? 0 : opening / 10F * 0.08F - 0.03F));
		GlStateManager.rotate((right ? 87.5F : opening / 10F * -20 + 90) + opening * (right ? 8 : 12) + (Mth.sin(time / 37) + 1) * 2.5f, 0F, 1F, 0F);
		GlStateManager.rotate((Mth.cos(time / 43) + 1) * 2.5f, 0F, 0F, 1F);

		Minecraft mc = Minecraft.getInstance();
		if (model == null) model = new BookModel(mc.getEntityModels().bakeLayer(ModelLayers.BOOK));
		model.setupAnim(0, 0, 0, opening / 12F);
		MultiBufferSource.BufferSource source = GlStateManager.OWN_BUFFERS;
		model.renderToBuffer(new PoseStack(), source.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), GlStateManager.light(), OverlayTexture.NO_OVERLAY, -1);
		source.endBatch();

		GlStateManager.rotate(180F, 0F, 0F, 1F);
		if (opening < 3) drawCover();
		if (opening <= 6 || !NBTHelper.getBoolean(stack, "has_spell", false)) return;
		drawStructure(stack, right);
		drawItems(stack, right);
		// Items change how things are lit, and the other hand may be drawn after this one.
		if (mc.level.effects().constantAmbientLight()) Lighting.setupNetherLevel();
		else Lighting.setupLevel();
	}

	private static void drawCover() {
		Font font = Minecraft.getInstance().font;
		GlStateManager.pushMatrix();
		GlStateManager.translate(-0.30F, -0.24F, -0.07F);
		GlStateManager.scale(0.003F, 0.003F, -0.003F);
		float y = 70;
		for (String word : I18n.get("wizardry.book.title").split(" ")) {
			Text.draw(word, 38 - font.width(word) / 2f, y, 0xFF00FFFF);
			y += font.lineHeight;
		}
		String subtitle = font.plainSubstrByWidth(I18n.get("wizardry.book.subtitle"), 120);
		GlStateManager.translate(78, y + 2, 0);
		GlStateManager.scale(0.6F, 0.6F, 0.6F);
		Text.draw("§o" + subtitle, -font.width(subtitle), 0, 0xFF00FFFF);
		GlStateManager.popMatrix();
	}

	private static void drawStructure(ItemStack stack, boolean right) {
		GlStateManager.pushMatrix();
		GlStateManager.rotate(60, 0, 1, 0);
		GlStateManager.translate(-0.30F, -0.14F, -0.07F);
		GlStateManager.scale(0.003F, 0.003F, -0.003F);
		GlStateManager.translate(-10, -30, -5);
		if (right) drawHint(-30, -25);
		Text.draw(getPage(stack).lines, 0, 0, 9, 0xFF000000);
		GlStateManager.popMatrix();
	}

	private static void drawItems(ItemStack stack, boolean right) {
		GlStateManager.pushMatrix();
		GlStateManager.rotate(120, 0, 1, 0);
		GlStateManager.translate(-0.30F, -0.14F, -0.07F);
		GlStateManager.scale(0.003F, 0.003F, -0.003F);
		GlStateManager.translate(115, -30, 0);
		if (!right) drawHint(0, 0);
		List<ItemStack> items = getPage(stack).items;
		int first = NBTHelper.getInt(stack, "page", 0) * ITEMS_PER_PAGE;
		for (int i = 0; first + i < items.size() && i < ITEMS_PER_PAGE; i++) {
			int x = i % 3 * 32;
			int y = i / 3 * 16;
			GlStateManager.pushMatrix();
			GlStateManager.translate(x, y, 0);
			// Flat, so the items lie on the page.
			GlStateManager.scale(1, 1, 0.01);
			Text.item(items.get(first + i), 0, 0);
			GlStateManager.popMatrix();
			if (first + i == items.size() - 1) continue;
			GlStateManager.pushMatrix();
			GlStateManager.translate(x + 32, y + 13, 0);
			GlStateManager.rotate(180, 0, 0, 1);
			GlStateManager.color(0, 1f, 1f, 1f);
			GlStateManager.disableCull();
			ARROW.bind();
			ARROW.draw(0, 0, 0, 16, 8);
			GlStateManager.color(1, 1f, 1f, 1f);
			GlStateManager.popMatrix();
		}
		GlStateManager.popMatrix();
	}

	private static void drawHint(float x, float y) {
		GlStateManager.disableDepth();
		Text.draw(I18n.get("wizardry.book.shift_scroll"), x, y - 20, 0xFFFFD700, true);
		Text.draw(I18n.get("wizardry.book.open_recipe_tab"), x, y - 11, 0xFFFFD700, true);
		GlStateManager.enableDepth();
	}

	private static List<String> getSpellStructureLines(ItemStack stack) {
		ListTag modules = NBTHelper.getList(stack, NBTConstants.NBT.SPELL, Tag.TAG_STRING);
		if (modules == null) return List.of();
		List<String> lines = new ArrayList<>();
		lines.add("Spell Structure:");
		for (List<ModuleInstance> spell : SpellUtils.getEssentialModules(SpellUtils.deserializeModuleList(modules))) {
			int depth = 0;
			for (ModuleInstance module : spell) {
				lines.add(depth == 0 ? " - " + module.getReadableName() : " ".repeat(Math.min(depth * 3, 17)) + "|_ " + module.getReadableName());
				depth++;
			}
		}
		int pages = (lines.size() - 1) / LINES_PER_PAGE;
		int start = Math.min(NBTHelper.getInt(stack, "page", 0), pages) * LINES_PER_PAGE;
		return lines.subList(start, Math.min(lines.size(), start + LINES_PER_PAGE));
	}

	private static List<ItemStack> getSpellInventory(ItemStack stack) {
		ListTag spell = NBTHelper.getList(stack, NBTConstants.NBT.SPELL, Tag.TAG_STRING);
		if (spell == null) return List.of();
		return SpellUtils.getSpellItems(SpellUtils.deserializeModuleList(spell)).stream().filter(item -> !item.isEmpty()).toList();
	}
}

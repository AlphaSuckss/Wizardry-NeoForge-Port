package com.teamwizardry.wizardry.client.gui.book;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.structure.WizardryStructure;
import com.teamwizardry.wizardry.crafting.irecipies.SpecialRecipe;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The guide: a list of categories, the entries of one, the pages of an entry, and what a search finds. */
@OnlyIn(Dist.CLIENT)
public class GuiBook extends Screen {
	private static final ResourceLocation TEXTURE = Wizardry.location("textures/gui/book/guide_book.png");
	private static final int WIDTH = 146;
	private static final int HEIGHT = 180;
	private static final int TEXT_X = 18;
	private static final int TEXT_Y = 14;
	private static final int TEXT_WIDTH = 108;
	private static final int LINE = 9;
	private static final int LINES = 16;
	private static final Style SMALL = Style.EMPTY.withFont(Minecraft.UNIFORM_FONT);

	private record Category(String title, ResourceLocation icon, List<Entry> entries) {
	}

	private record Entry(String title, ItemStack icon, JsonArray content, String searchText) {
	}

	/** An entry that fits the search. */
	private record Result(int category, int entry, int score) {
	}

	private enum View {
		HOME, CATEGORY, ENTRY, SPELL, SEARCH
	}

	private interface Page {
		void draw(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick);
	}

	/** Where the player was when the book was closed. */
	private static int lastCategory = -1;
	private static int lastEntry = -1;
	private static int lastPage;

	private final ItemStack stack;
	private final List<Category> categories = new ArrayList<>();
	private String title = "";
	private String subtitle = "";
	private int color = 0xFFFFFF;
	private List<Page> pages = List.of();
	private View view = View.HOME;
	private EditBox search;
	private String query = "";
	private List<Result> results = List.of();
	private int resultPage;
	private int left;
	private int top;

	public GuiBook(ItemStack stack) {
		super(stack.getHoverName());
		this.stack = stack;
	}

	private static JsonObject read(ResourceLocation location) throws IOException {
		try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(location.withPath(path -> "book/" + path + ".json"))) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private void load() {
		if (!categories.isEmpty()) return;
		try {
			JsonObject book = read(Wizardry.location("book"));
			title = GsonHelper.getAsString(book, "title");
			subtitle = GsonHelper.getAsString(book, "subtitle", "");
			color = Integer.decode(GsonHelper.getAsString(book, "color", "0xFFFFFF"));
			for (JsonElement element : GsonHelper.getAsJsonArray(book, "categories")) {
				JsonObject category = element.getAsJsonObject();
				List<Entry> entries = new ArrayList<>();
				for (JsonElement id : GsonHelper.getAsJsonArray(category, "entries")) {
					try {
						JsonObject entry = read(ResourceLocation.parse(id.getAsString()));
						JsonObject icon = GsonHelper.getAsJsonObject(entry, "icon", new JsonObject());
						Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(GsonHelper.getAsString(icon, "item", "minecraft:air")));
						JsonArray content = GsonHelper.getAsJsonArray(entry, "content");
						entries.add(new Entry(GsonHelper.getAsString(entry, "title"), ItemMod.stack(item, 1, GsonHelper.getAsInt(icon, "data", 0)), content, searchText(content)));
					} catch (IOException | RuntimeException e) {
						Wizardry.LOGGER.error("Could not read the book entry {}", id, e);
					}
				}
				ResourceLocation icon = ResourceLocation.parse(GsonHelper.getAsString(category, "icon"));
				categories.add(new Category(GsonHelper.getAsString(category, "title"), icon.withPath(path -> "textures/" + path + ".png"), entries));
			}
		} catch (IOException | RuntimeException e) {
			Wizardry.LOGGER.error("Could not read the guide book", e);
		}
	}

	private static String searchText(JsonArray content) {
		StringBuilder text = new StringBuilder();
		for (JsonElement element : content) if (element.isJsonPrimitive()) text.append(I18n.get(element.getAsString())).append(' ');
		return plain(text.toString());
	}

	/** Lower case, without line breaks and colours. */
	private static String plain(String text) {
		return text.replaceAll("<br>|\n", " ").replaceAll("[&§][0-9a-fk-or]", "").toLowerCase(Locale.ROOT);
	}

	@Override
	protected void init() {
		load();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		search = new EditBox(font, left + WIDTH + 14, top + 17, 54, 10, Component.translatable("wizardry.book.search"));
		search.setBordered(false);
		search.setMaxLength(40);
		search.setHint(Component.translatable("wizardry.book.search").withStyle(ChatFormatting.GRAY));
		search.setValue(query);
		search.setResponder(this::search);
		if (view == View.SPELL) openSpell();
		else if (view == View.SEARCH) openResults(resultPage);
		else open(lastCategory, lastEntry, lastPage);
	}

	private void search(String text) {
		if (text.equals(query)) return;
		query = text;
		if (query.isBlank()) {
			if (view == View.SEARCH) open(lastCategory, lastEntry, 0);
			return;
		}
		String[] words = plain(query).strip().split("\\s+");
		List<Result> found = new ArrayList<>();
		for (int category = 0; category < categories.size(); category++) {
			List<Entry> entries = categories.get(category).entries;
			for (int entry = 0; entry < entries.size(); entry++) {
				int score = score(entries.get(entry), words);
				if (score > 0) found.add(new Result(category, entry, score));
			}
		}
		found.sort(Comparator.comparingInt(Result::score).reversed());
		results = found;
		openResults(0);
	}

	/** Every word has to be in the entry. Words in the title count most. */
	private static int score(Entry entry, String[] words) {
		String title = plain(I18n.get(entry.title));
		int score = 0;
		for (String word : words) {
			int hits = title.startsWith(word) ? 2000 : title.contains(word) ? 1000 : 0;
			for (int i = entry.searchText.indexOf(word); i >= 0; i = entry.searchText.indexOf(word, i + word.length())) hits++;
			if (hits == 0) return 0;
			score += hits;
		}
		return score;
	}

	private void openResults(int page) {
		view = View.SEARCH;
		pages = emptyPages(Math.max(1, Mth.positiveCeilDiv(results.size(), 9)));
		resultPage = lastPage = Mth.clamp(page, 0, pages.size() - 1);
		rebuild();
	}

	private void open(int category, int entry, int page) {
		lastCategory = category < categories.size() ? category : -1;
		lastEntry = lastCategory >= 0 && entry < categories.get(lastCategory).entries.size() ? entry : -1;
		view = lastEntry >= 0 ? View.ENTRY : lastCategory >= 0 ? View.CATEGORY : View.HOME;
		if (lastEntry >= 0) pages = entryPages(categories.get(lastCategory).entries.get(lastEntry));
		else pages = emptyPages(lastCategory < 0 ? 1 : Math.max(1, Mth.positiveCeilDiv(categories.get(lastCategory).entries.size(), 9)));
		lastPage = Mth.clamp(page, 0, pages.size() - 1);
		rebuild();
	}

	private static List<Page> emptyPages(int count) {
		return Collections.nCopies(count, (graphics, x, y, mouseX, mouseY, partialTick) -> {
		});
	}

	private void openSpell() {
		pages = spellPages();
		lastPage = 0;
		view = View.SPELL;
		rebuild();
	}

	private void turn(int direction) {
		lastPage = Mth.clamp(lastPage + direction, 0, pages.size() - 1);
		if (view == View.SEARCH) resultPage = lastPage;
		rebuild();
	}

	private void back() {
		switch (view) {
			case SPELL -> open(lastCategory, lastEntry, 0);
			case ENTRY -> {
				if (query.isBlank()) open(lastCategory, -1, lastEntry / 9);
				else openResults(resultPage);
			}
			case SEARCH -> {
				lastCategory = lastEntry = -1;
				search.setValue("");
			}
			default -> open(-1, -1, 0);
		}
	}

	/** Puts the buttons of the current page on the screen. */
	private void rebuild() {
		clearWidgets();
		addRenderableOnly(new Bookmark(left + WIDTH - 4, top + 14, Component.empty(), () -> {
		}));
		addRenderableWidget(search);
		if (lastPage > 0) addRenderableWidget(new PageButton(left + 18, top + HEIGHT + 2, 18, 10, 0, 190, 18, 190, () -> turn(-1)));
		if (lastPage < pages.size() - 1) addRenderableWidget(new PageButton(left + WIDTH - 36, top + HEIGHT + 2, 18, 10, 0, 180, 18, 180, () -> turn(1)));
		if (view != View.HOME) addRenderableWidget(new PageButton(left + WIDTH / 2 - 9, top + HEIGHT + 2, 18, 9, 36, 189, 36, 180, this::back));
		if (NBTHelper.getBoolean(stack, "has_spell", false) && view != View.SPELL) addRenderableWidget(new Bookmark(left + WIDTH - 4, top + 30, Component.translatable("wizardry.book.spell_recipe_recipe"), this::openSpell));

		if (view == View.SPELL || view == View.ENTRY) return;
		if (view == View.SEARCH) {
			for (int i = lastPage * 9; i < Math.min(results.size(), lastPage * 9 + 9); i++) {
				Result result = results.get(i);
				addRenderableWidget(new EntryButton(left + TEXT_X - 2, top + 26 + i % 9 * 16, categories.get(result.category).entries.get(result.entry), () -> open(result.category, result.entry, 0)));
			}
			return;
		}
		if (view == View.HOME) {
			for (int i = 0; i < categories.size(); i++) {
				int category = i;
				addRenderableWidget(new CategoryButton(left + 34 + i % 2 * 44, top + 64 + i / 2 * 44, categories.get(i), () -> open(category, -1, 0)));
			}
			return;
		}
		List<Entry> entries = categories.get(lastCategory).entries;
		for (int i = lastPage * 9; i < Math.min(entries.size(), lastPage * 9 + 9); i++) {
			int entry = i;
			addRenderableWidget(new EntryButton(left + TEXT_X - 2, top + 26 + i % 9 * 16, entries.get(i), () -> open(lastCategory, entry, 0)));
		}
	}

	private List<FormattedCharSequence> wrap(String text) {
		List<FormattedCharSequence> lines = new ArrayList<>();
		for (String paragraph : text.replaceAll("&([0-9a-fk-or])", "§$1").split("<br>|\n")) {
			if (paragraph.isBlank()) lines.add(FormattedCharSequence.EMPTY);
			else lines.addAll(font.split(Component.literal(paragraph).withStyle(SMALL), TEXT_WIDTH));
		}
		return lines;
	}

	private List<Page> textPages(List<FormattedCharSequence> lines) {
		List<Page> result = new ArrayList<>();
		for (int i = 0; i < lines.size(); i += LINES) {
			List<FormattedCharSequence> part = lines.subList(i, Math.min(lines.size(), i + LINES));
			result.add((graphics, x, y, mouseX, mouseY, partialTick) -> {
				for (int line = 0; line < part.size(); line++) graphics.drawString(font, part.get(line), x, y + line * LINE, 0x000000, false);
			});
		}
		return result;
	}

	private List<Page> entryPages(Entry entry) {
		List<Page> result = new ArrayList<>();
		for (JsonElement element : entry.content) {
			if (element.isJsonPrimitive()) {
				result.addAll(textPages(wrap(I18n.get(element.getAsString()))));
				continue;
			}
			JsonObject object = element.getAsJsonObject();
			switch (GsonHelper.getAsString(object, "type")) {
				case "recipe" -> minecraft.level.getRecipeManager().byKey(ResourceLocation.parse(GsonHelper.getAsString(object, "recipe"))).ifPresent(recipe -> result.add(recipePage(recipe.value())));
				case "wizardry_structure" -> result.add(structurePage(ModStructures.structureManager.getStructure(ResourceLocation.parse(GsonHelper.getAsString(object, "name")))));
				default -> Wizardry.LOGGER.warn("Unknown part of a book entry: {}", object);
			}
		}
		return result.isEmpty() ? emptyPages(1) : result;
	}

	private Page recipePage(Recipe<?> recipe) {
		List<Ingredient> ingredients = recipe instanceof SpecialRecipe special ? special.getShownIngredients() : recipe.getIngredients();
		ItemStack result = recipe instanceof SpecialRecipe special ? special.getShownResult() : recipe.getResultItem(minecraft.level.registryAccess());
		int columns = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
		return (graphics, x, y, mouseX, mouseY, partialTick) -> {
			int gridX = x + TEXT_WIDTH / 2 - 27;
			for (int i = 0; i < 9; i++) graphics.fill(gridX + i % 3 * 18, y + 14 + i / 3 * 18, gridX + i % 3 * 18 + 17, y + 31 + i / 3 * 18, 0x30000000);
			for (int i = 0; i < ingredients.size(); i++) {
				ItemStack[] items = ingredients.get(i).getItems();
				if (items.length == 0) continue;
				drawItem(graphics, items[(int) (Util.getMillis() / 1000 % items.length)], gridX + i % columns * 18, y + 14 + i / columns * 18, mouseX, mouseY);
			}
			graphics.drawString(font, "↓", x + TEXT_WIDTH / 2 - 3, y + 74, 0x8B5A2B, false);
			graphics.fill(x + TEXT_WIDTH / 2 - 10, y + 90, x + TEXT_WIDTH / 2 + 10, y + 110, 0x30000000);
			drawItem(graphics, result, x + TEXT_WIDTH / 2 - 8, y + 92, mouseX, mouseY);
			FormattedCharSequence name = font.split(result.getHoverName().copy().withStyle(SMALL), TEXT_WIDTH).getFirst();
			graphics.drawString(font, name, x + (TEXT_WIDTH - font.width(name)) / 2, y + 116, 0x000000, false);
		};
	}

	private void drawItem(GuiGraphics graphics, ItemStack item, int x, int y, int mouseX, int mouseY) {
		graphics.renderItem(item, x, y);
		graphics.renderItemDecorations(font, item, x, y);
		if (!item.isEmpty() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) setTooltipForNextRenderPass(getTooltipFromItem(minecraft, item).stream().map(Component::getVisualOrderText).toList());
	}

	private Page structurePage(WizardryStructure structure) {
		BoundingBox box = BoundingBox.encapsulatingPositions(structure.getParts().stream().map(WizardryStructure.Part::pos).toList()).orElseThrow();
		float size = 72f / Math.max(box.getXSpan(), Math.max(box.getYSpan(), box.getZSpan()));
		Map<String, Integer> blocks = new LinkedHashMap<>();
		Map<String, ItemStack> items = new HashMap<>();
		for (WizardryStructure.Part part : structure.getParts()) {
			ItemStack item = new ItemStack(part.state().getBlock());
			if (item.isEmpty()) item = new ItemStack(part.state().getFluidState().getType().getBucket());
			if (item.isEmpty()) continue;
			String name = item.getHoverName().getString();
			items.put(name, item);
			blocks.merge(name, 1, Integer::sum);
		}
		return (graphics, x, y, mouseX, mouseY, partialTick) -> {
			PoseStack pose = graphics.pose();
			pose.pushPose();
			pose.translate(x + TEXT_WIDTH / 2f, y + 48, 150);
			pose.scale(size, -size, size);
			pose.mulPose(Axis.XP.rotationDegrees(25));
			pose.mulPose(Axis.YP.rotationDegrees((Util.getMillis() / 40f) % 360));
			pose.translate(-(box.minX() + box.maxX() + 1) / 2f, -(box.minY() + box.maxY() + 1) / 2f, -(box.minZ() + box.maxZ() + 1) / 2f);
			Lighting.setupFor3DItems();
			for (WizardryStructure.Part part : structure.getParts()) {
				BlockState state = part.state();
				if (state.getRenderShape() != RenderShape.MODEL) continue;
				pose.pushPose();
				pose.translate(part.pos().getX(), part.pos().getY(), part.pos().getZ());
				minecraft.getBlockRenderer().renderSingleBlock(state, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
				pose.popPose();
			}
			graphics.flush();
			pose.popPose();
			int i = 0;
			for (Map.Entry<String, Integer> entry : blocks.entrySet()) {
				drawItem(graphics, items.get(entry.getKey()).copyWithCount(entry.getValue()), x + i % 6 * 18, y + 102 + i / 6 * 18, mouseX, mouseY);
				i++;
			}
		};
	}

	/** The spell that the worktable put in the book: what it does, and what to throw on the crafting altar. */
	private List<Page> spellPages() {
		ListTag tag = NBTHelper.getList(stack, NBTConstants.NBT.SPELL, Tag.TAG_STRING);
		if (tag == null) return emptyPages(1);
		List<List<ModuleInstance>> spells = SpellUtils.deserializeModuleList(tag);
		List<FormattedCharSequence> lines = new ArrayList<>(wrap("§n" + I18n.get("wizardry.book.spell_recipe_structure")));
		for (List<ModuleInstance> spell : SpellUtils.getEssentialModules(spells)) {
			int depth = 0;
			for (ModuleInstance module : spell) lines.addAll(wrap(" ".repeat(Math.min(depth++ * 2, 12)) + "- " + module.getReadableName()));
		}
		List<Page> result = new ArrayList<>(textPages(lines));
		List<ItemStack> items = SpellUtils.getSpellItems(spells).stream().filter(item -> !item.isEmpty()).toList();
		for (int i = 0; i < items.size(); i += 35) {
			List<ItemStack> part = items.subList(i, Math.min(items.size(), i + 35));
			result.add((graphics, x, y, mouseX, mouseY, partialTick) -> {
				graphics.drawString(font, Component.translatable("wizardry.book.spell_recipe_recipe").withStyle(SMALL.withUnderlined(true)), x, y, 0x000000, false);
				for (int item = 0; item < part.size(); item++) drawItem(graphics, part.get(item), x + item % 5 * 21, y + 14 + item / 5 * 18, mouseX, mouseY);
			});
		}
		return result;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
		graphics.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, 300, 300);
		graphics.setColor(1, 1, 1, 1);
		graphics.blit(TEXTURE, left, top, 146, 0, WIDTH, HEIGHT, 300, 300);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		RenderSystem.enableBlend();
		graphics.blit(TEXTURE, left + WIDTH + 1, top + 14, 54, 180, 12, 12, 300, 300);
		if (view == View.HOME) {
			centered(graphics, Component.translatable(title), top + 24);
			centered(graphics, Component.translatable(subtitle).withStyle(ChatFormatting.ITALIC), top + 40);
			return;
		}
		if (view == View.SEARCH) {
			centered(graphics, Component.translatable("wizardry.book.search"), top + 12);
			if (results.isEmpty()) centered(graphics, Component.translatable("wizardry.book.search.none").withStyle(ChatFormatting.ITALIC), top + 40);
			return;
		}
		if (view == View.CATEGORY) {
			centered(graphics, Component.translatable(categories.get(lastCategory).title), top + 12);
			return;
		}
		pages.get(lastPage).draw(graphics, left + TEXT_X, top + TEXT_Y, mouseX, mouseY, partialTick);
		if (pages.size() > 1) centered(graphics, Component.literal(lastPage + 1 + "/" + pages.size()), top + HEIGHT - 19);
	}

	/** Draws one centred line, shrunk when it is too wide for the page. */
	private void centered(GuiGraphics graphics, MutableComponent text, int y) {
		FormattedCharSequence line = text.withStyle(style -> style.withFont(Minecraft.UNIFORM_FONT)).getVisualOrderText();
		int width = font.width(line);
		float scale = Math.min(1, (TEXT_WIDTH + 20f) / Math.max(1, width));
		graphics.pose().pushPose();
		graphics.pose().translate(left + WIDTH / 2f, y + font.lineHeight * (1 - scale) / 2, 0);
		graphics.pose().scale(scale, scale, 1);
		graphics.drawString(font, line, -width / 2, 0, 0x000000, false);
		graphics.pose().popPose();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		turn(scrollY < 0 ? 1 : -1);
		return true;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 1) {
			back();
			return true;
		}
		// The whole bookmark, not only the text box on it.
		if (mouseX >= left + WIDTH - 4 && mouseX < left + WIDTH + 76 && mouseY >= top + 14 && mouseY < top + 27) {
			setFocused(search);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		if (super.keyPressed(key, scanCode, modifiers)) return true;
		if (search.isFocused()) return false;
		if (!minecraft.options.keyInventory.matches(key, scanCode)) return false;
		onClose();
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private abstract static class BookButton extends AbstractButton {
		private final Runnable action;

		private BookButton(int x, int y, int width, int height, Component name, Runnable action) {
			super(x, y, width, height, name);
			this.action = action;
		}

		@Override
		public void onPress() {
			action.run();
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}

	private static class PageButton extends BookButton {
		private final int u, v, hoverU, hoverV;

		private PageButton(int x, int y, int width, int height, int u, int v, int hoverU, int hoverV, Runnable action) {
			super(x, y, width, height, Component.empty(), action);
			this.u = u;
			this.v = v;
			this.hoverU = hoverU;
			this.hoverV = hoverV;
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			graphics.blit(TEXTURE, getX(), getY(), isHovered() ? hoverU : u, isHovered() ? hoverV : v, width, height, 300, 300);
		}
	}

	private static class Bookmark extends BookButton {
		private Bookmark(int x, int y, Component name, Runnable action) {
			super(x, y, 80, 13, name, action);
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			graphics.setColor(0, isHovered() ? 0.8f : 0.6f, isHovered() ? 0.7f : 0.5f, 1);
			graphics.blit(TEXTURE, getX(), getY(), 133 - width, 231, width, height, 300, 300);
			graphics.setColor(1, 1, 1, 1);
			graphics.drawString(Minecraft.getInstance().font, getMessage().copy().withStyle(SMALL), getX() + 6, getY() + 2, 0xFFFFFF, false);
		}
	}

	private static class CategoryButton extends BookButton {
		private final Category category;

		private CategoryButton(int x, int y, Category category, Runnable action) {
			super(x, y, 34, 34, Component.translatable(category.title), action);
			this.category = category;
			setTooltip(Tooltip.create(getMessage()));
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			float shade = isHovered() ? 0.45f : 0.2f;
			graphics.setColor(0, shade, shade, 1);
			RenderSystem.enableBlend();
			graphics.blit(category.icon, getX() + 5, getY() + 5, 24, 24, 0, 0, 1, 1, 1, 1);
			graphics.setColor(1, 1, 1, 1);
		}
	}

	private static class EntryButton extends BookButton {
		private final Entry entry;

		private EntryButton(int x, int y, Entry entry, Runnable action) {
			super(x, y, TEXT_WIDTH + 4, 16, Component.translatable(entry.title), action);
			this.entry = entry;
			if (Minecraft.getInstance().font.width(getMessage().copy().withStyle(SMALL)) > width - 20) setTooltip(Tooltip.create(getMessage()));
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			Font font = Minecraft.getInstance().font;
			graphics.renderItem(entry.icon, getX(), getY());
			FormattedText shown = font.substrByWidth(getMessage().copy().withStyle(SMALL.withItalic(isHovered())), width - 20);
			graphics.drawString(font, Language.getInstance().getVisualOrder(shown), getX() + 20, getY() + 4, isHovered() ? 0x006655 : 0x000000, false);
		}
	}
}

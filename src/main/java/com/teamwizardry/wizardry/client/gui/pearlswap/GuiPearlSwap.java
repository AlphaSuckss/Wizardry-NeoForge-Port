package com.teamwizardry.wizardry.client.gui.pearlswap;

import com.mojang.blaze3d.platform.Window;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.item.INacreProduct;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlStorageHolder;
import com.teamwizardry.wizardry.api.item.pearlswapping.IPearlSwappable;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.client.gui.worktable.TableModule;
import com.teamwizardry.wizardry.common.network.pearlswapping.PacketRemovePearlFromBelt;
import com.teamwizardry.wizardry.common.network.pearlswapping.PacketSuccPearlsToStorageHolder;
import com.teamwizardry.wizardry.common.network.pearlswapping.PacketSwapPearl;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.animator.Animator;
import com.teamwizardry.wizardry.lib.features.animator.Easing;
import com.teamwizardry.wizardry.lib.features.animator.animations.BasicAnimation;
import com.teamwizardry.wizardry.lib.features.animator.animations.ScheduledEventAnimation;
import com.teamwizardry.wizardry.lib.features.gui.GuiBase;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponentEvents;
import com.teamwizardry.wizardry.lib.features.gui.components.ComponentVoid;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.lib.features.sprite.Sprite;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import com.teamwizardry.wizardry.lib.gl.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.function.BiFunction;

import static java.lang.Math.PI;

public class GuiPearlSwap extends GuiBase {

	/**
	 * Background base for spell component icons.
	 */
	private static final Sprite spritePlate = new Sprite(Wizardry.location("textures/gui/worktable/plate.png"));
	public final float[] slotRadii = new float[ConfigValues.pearlBeltInvSize];
	public final float[] itemDilaters = new float[ConfigValues.pearlBeltInvSize];
	private final Animator ANIMATOR = new Animator();
	private final BasicAnimation[] slotRadiusAnimations = new BasicAnimation[ConfigValues.pearlBeltInvSize];
	private final BasicAnimation[] itemDilationAnimations = new BasicAnimation[ConfigValues.pearlBeltInvSize];
	public double heartBeatRadius = 0.0;
	public double parasolGradientRadius = 0;
	public float color = RandUtil.nextFloat();
	public ComponentVoid componentCentralCircle;
	public float lockTransition = 0f;
	private BasicAnimation<ComponentVoid> centerRadiusAnim;
	private BasicAnimation<GuiPearlSwap> heartBeatAnim = new BasicAnimation<>(this, "heartBeatRadius");
	private BasicAnimation<GuiPearlSwap> colorAnim = new BasicAnimation<>(this, "color");
	private String centerText;
	private boolean lock = false;
	private int lockTicks;

	public GuiPearlSwap() {
		super(100, 100);

		ItemStack pearlStorageStack = getStorageHolderStack();
		if (pearlStorageStack.isEmpty()) return;
		IPearlStorageHolder pearlStorage = (IPearlStorageHolder) pearlStorageStack.getItem();

		componentCentralCircle = new ComponentVoid(0, 0, 0, 0);
		getMainComponents().add(componentCentralCircle);

		double centerRad = pearlStorage.getPearlCount(pearlStorageStack) == 0 ? getGuiHeight() : getGuiHeight() * 0.75;
		centerRadiusAnim = (BasicAnimation<ComponentVoid>) new BasicAnimation<>(componentCentralCircle, "size.x").from(0).to(centerRad).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);

		int count = pearlStorage.getPearlCount(pearlStorageStack);
		if (count > 0) {
			new BasicAnimation<>(this, "parasolGradientRadius").to(centerRad * 1.5).ease(Easing.easeOutQuart).duration(15).addTo(ANIMATOR);
			dilateItems();
		}
		ANIMATOR.add(colorAnim, heartBeatAnim);

		updateText(Minecraft.getInstance().player.getMainHandItem(), pearlStorageStack, pearlStorage);

		componentCentralCircle.BUS.hook(GuiComponentEvents.ComponentTickEvent.class, event -> {
			if (lock) {
				// The server does not answer when the belt is gone.
				if (++lockTicks > 40) unlock();
				return;
			}

			ItemStack stack = getStorageHolderStack();
			if (stack.isEmpty()) return;
			IPearlStorageHolder holder = (IPearlStorageHolder) stack.getItem();

			updateText(Minecraft.getInstance().player.getMainHandItem(), stack, holder);

			runAnimations();

			Vec2d mouse = getMouseFromCenter();
			if (mouse.length() <= componentCentralCircle.getSize().getX()) {
				unSelectAll();
				return;
			}
			double pointerAngle = getAngle(mouse);

			int pearlCount = Math.max(holder.getPearlCount(stack), 0);
			if (pearlCount != 0) {

				double anglePerColor = 2.0 * PI / (double) pearlCount;
				int pointerIndex = Math.min((int) (pointerAngle / anglePerColor), pearlCount - 1);

				select(pointerIndex);
			}
		});

		componentCentralCircle.BUS.hook(GuiComponentEvents.PreDrawEvent.class, event -> {
			Tessellator tess = Tessellator.getInstance();
			BufferBuilder bb = tess.getBuffer();

			ItemStack stack = getStorageHolderStack();
			if (stack.isEmpty()) return;
			IPearlStorageHolder holder = (IPearlStorageHolder) stack.getItem();

			renderCenteralCircle(tess, bb, event.component.getSize().getX());
			renderParasol(tess, bb, stack, holder, event.component.getSize().getX());

		});
	}

	/** Where the mouse is, in GUI pixels from the middle of the screen. */
	private static Vec2d getMouseFromCenter() {
		MouseHandler mouse = Minecraft.getInstance().mouseHandler;
		Window window = Minecraft.getInstance().getWindow();
		return new Vec2d((mouse.xpos() / window.getScreenWidth() - 0.5) * window.getGuiScaledWidth(), (mouse.ypos() / window.getScreenHeight() - 0.5) * window.getGuiScaledHeight());
	}

	private static double getAngle(Vec2d mouse) {
		return (Math.atan2(mouse.getY(), mouse.getX()) + PI * 2) % (PI * 2);
	}

	@Override
	public boolean mouseClicked(double x, double y, int mouseButton) {
		super.mouseClicked(x, y, mouseButton);
		if (mouseButton == 0 && !lock) click();
		return true;
	}

	private void click() {

		Player player = Minecraft.getInstance().player;
		ItemStack heldItem = player.getMainHandItem();

		ItemStack stack = getStorageHolderStack();
		if (stack.isEmpty() || componentCentralCircle == null) return;
		IPearlStorageHolder holder = (IPearlStorageHolder) stack.getItem();

		IItemHandler handler = holder.getPearls(stack);
		if (handler == null) return;


		Vec2d mouse = getMouseFromCenter();
		if (mouse.length() <= componentCentralCircle.getSize().getX()) {
			if (heldItem.getItem() instanceof IPearlStorageHolder) succPearlsToBelt();
			return;
		}
		double pointerAngle = getAngle(mouse);

		int pearlCount = Math.max(holder.getPearlCount(stack), 0);
		if (pearlCount != 0) {

			double anglePerColor = 2.0 * PI / (double) pearlCount;
			int pointerIndex = Math.min((int) (pointerAngle / anglePerColor), pearlCount - 1);

			if (heldItem.getItem() instanceof IPearlStorageHolder) {
				popPearlFromBelt(pointerIndex);
			} else if (heldItem.getItem() instanceof IPearlSwappable) {
				swapPearl(pointerIndex);
			}
		}
	}

	private void updateText(ItemStack heldItem, ItemStack pearlStorageStack, IPearlStorageHolder pearlStorage) {
		int count = pearlStorage.getPearlCount(pearlStorageStack);
		if (count > 0) {

			IItemHandler itemHandler = pearlStorage.getPearls(pearlStorageStack);
			if (itemHandler != null) {
				if (heldItem.getItem() instanceof IPearlStorageHolder) {
					if (count >= itemHandler.getSlots()) {
						centerText = I18n.get("wizardry.pearlui.belt_full") + "\n\n" + I18n.get("wizardry.pearlui.pop_pearls");
					} else {
						centerText = I18n.get("wizardry.pearlui.pop_pearls") + "\n\n" + I18n.get("wizardry.pearlui.attach_pearls");
					}
				} else if (heldItem.getItem() instanceof IPearlSwappable) {
					centerText = I18n.get("wizardry.pearlui.pop_pearls");
				}
			}
		} else if (heldItem.getItem() instanceof IPearlStorageHolder) {
			centerText = I18n.get("wizardry.pearlui.attach_pearls");
		}
	}

	public void lock() {
		lock = true;
		lockTicks = 0;
		unSelectAll();
		new BasicAnimation<>(this, "lockTransition").to(1f).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
	}

	public void unlock() {
		lock = false;
		new BasicAnimation<>(this, "lockTransition").to(0f).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
	}

	public void update(int originalPearlCount, int newPearlCount, int index) {
		unlock();

		Player player = Minecraft.getInstance().player;

		if (originalPearlCount != newPearlCount) {
			if (originalPearlCount == 0) {
				dilateItems();
			} else {
				contractItems();

				if (newPearlCount != 0)
					ANIMATOR.add(new ScheduledEventAnimation(10, this::dilateItems));
			}

			player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.POP, SoundSource.NEUTRAL, 1f, 1f, false);
		} else if (newPearlCount != 0 && index != -1) {
			if (index >= itemDilaters.length) return;
			contractItem(index);
			ANIMATOR.add(new ScheduledEventAnimation(10, () -> dilateItem(index)));
			player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.POP, SoundSource.NEUTRAL, 1f, 1f, false);
		} else {
			player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.SPELL_FAIL, SoundSource.NEUTRAL, 1f, 1f, false);
		}

		double centerRad = newPearlCount == 0 ? getGuiHeight() : getGuiHeight() * 0.75;
		new BasicAnimation<>(this, "parasolGradientRadius").to(centerRad * 1.5).ease(Easing.easeOutQuart).duration(15).addTo(ANIMATOR);
		centerRadiusAnim = (BasicAnimation<ComponentVoid>) new BasicAnimation<>(componentCentralCircle, "size.x").to(centerRad).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
	}

	private ItemStack getStorageHolderStack() {
		Player player = Minecraft.getInstance().player;

		ItemStack heldItem = player.getMainHandItem();

		if (heldItem.getItem() instanceof IPearlStorageHolder) {

			return heldItem;

		} else if (heldItem.getItem() instanceof IPearlSwappable) {

			return BaublesSupport.getPearlBelt(player);
		} else return ItemStack.EMPTY;
	}

	private void popPearlFromBelt(int index) {
		PacketHandler.NETWORK.sendToServer(new PacketRemovePearlFromBelt(index));
		lock();
	}

	private void swapPearl(int index) {
		PacketHandler.NETWORK.sendToServer(new PacketSwapPearl(index));
		lock();
	}

	private void succPearlsToBelt() {
		PacketHandler.NETWORK.sendToServer(new PacketSuccPearlsToStorageHolder());
		lock();
	}

	private void unSelectAll() {
		for (int i = 0; i < slotRadiusAnimations.length; i++) unSelect(i);
	}

	private final float[] slotTargets = new float[ConfigValues.pearlBeltInvSize];

	/** Whether a slot is on its way there. If not, it will be. */
	private boolean isMovingTo(int i, float target) {
		if (slotTargets[i] == target && slotRadiusAnimations[i] != null && !slotRadiusAnimations[i].getFinished()) return true;
		slotTargets[i] = target;
		return false;
	}

	private void unSelect(int i) {
		if (slotRadii[i] == 0f || isMovingTo(i, 0)) return;

		slotRadiusAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "slotRadii[" + i + "]").to(0f).ease(Easing.easeOutQuint).duration(10).addTo(ANIMATOR);
	}

	private void select(int i) {
		for (int j = 0; j < slotRadiusAnimations.length; j++) {
			if (i != j) unSelect(j);
		}

		if (slotRadii[i] == 1f || isMovingTo(i, 1)) return;

		slotRadiusAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "slotRadii[" + i + "]").to(1f).ease(Easing.easeOutQuint).duration(10).addTo(ANIMATOR);
	}

	private void dilateItem(int i) {
		if (itemDilationAnimations[i] != null) {
			itemDilationAnimations[i] = null;
		}
		itemDilationAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "itemDilaters[" + i + "]").from(0f).to(1f).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
		unSelect(i);
	}

	private void dilateItems() {
		for (int i = 0; i < itemDilaters.length; i++) {
			if (itemDilationAnimations[i] != null) {
				itemDilationAnimations[i] = null;
			}
			itemDilationAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "itemDilaters[" + i + "]").to(1f).ease(Easing.easeOutQuint).start(1.5f * (i + 1)).duration(20).addTo(ANIMATOR);
			unSelect(i);
		}
	}

	private void contractItem(int i) {
		if (itemDilationAnimations[i] != null) {
			itemDilationAnimations[i] = null;
		}
		itemDilationAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "itemDilaters[" + i + "]").from(1f).to(0f).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
		unSelect(i);
	}

	private void contractItems() {
		for (int i = 0; i < itemDilaters.length; i++) {
			if (itemDilationAnimations[i] != null) {
				itemDilationAnimations[i] = null;
			}
			itemDilationAnimations[i] = (BasicAnimation) new BasicAnimation<>(this, "itemDilaters[" + i + "]").to(0f).ease(Easing.easeOutQuint).duration(20).addTo(ANIMATOR);
			unSelect(i);
		}
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	private void renderParasol(Tessellator tess, BufferBuilder bb, ItemStack holderStack, IPearlStorageHolder holder, double radius) {
		int pearlCount = holder.getPearlCount(holderStack);
		IItemHandler handler = holder.getPearls(holderStack);
		if (pearlCount != 0 && handler != null) {

			double innerRadius = radius + 0.5;
			int numSegmentsPerArc = (int) Math.ceil(360d / pearlCount);
			float anglePerColor = (float) (2 * PI / pearlCount);
			float anglePerSegment = anglePerColor / numSegmentsPerArc;
			float angle = 0;

			for (int j = 0; j < pearlCount; j++, angle += anglePerColor) {
				ItemStack pearl = handler.getStackInSlot(j);
				if (!(pearl.getItem() instanceof INacreProduct)) continue;
				INacreProduct product = (INacreProduct) pearl.getItem();
				BiFunction<ItemStack, Integer, Integer> function = product.getItemColorFunction();
				if (function == null) continue;

				int colorInt = function.apply(pearl, 0);
				Color color = new Color(colorInt);

				double outerRadius = parasolGradientRadius + (slotRadii[j]);// + (scrollSlot == j ? SELECTOR_SHIFT : 0);

				GlStateManager.pushMatrix();
				GlStateManager.enableBlend();
				GlStateManager.disableTexture2D();
				GlStateManager.disableCull();

				GlStateManager.translate(getGuiWidth() / 2.0, getGuiHeight() / 2.0, 0);

				bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
				for (int i = 0; i < numSegmentsPerArc; i++) {
					float currentAngle = i * anglePerSegment + angle;
					bb.pos(innerRadius * Mth.cos(currentAngle), innerRadius * Mth.sin(currentAngle), 0).color(color.getRed(), color.getGreen(), color.getBlue(), (int) (itemDilaters[j] * 255)).endVertex();
					bb.pos(innerRadius * Mth.cos(currentAngle + anglePerSegment), innerRadius * Mth.sin(currentAngle + anglePerSegment), 0).color(color.getRed(), color.getGreen(), color.getBlue(), (int) (itemDilaters[j] * 255)).endVertex();
					bb.pos(outerRadius * Mth.cos(currentAngle + anglePerSegment), outerRadius * Mth.sin(currentAngle + anglePerSegment), 0).color(color.getRed(), color.getGreen(), color.getBlue(), 0).endVertex();
					bb.pos(outerRadius * Mth.cos(currentAngle), outerRadius * Mth.sin(currentAngle), 0).color(color.getRed(), color.getGreen(), color.getBlue(), 0).endVertex();
				}
				tess.draw();

				float centerAngle = angle + anglePerColor / 2;
				Vec3 inner = new Vec3(innerRadius * Mth.cos(centerAngle), innerRadius * Mth.sin(centerAngle), 0);
				Vec3 outer = new Vec3(outerRadius * Mth.cos(centerAngle), outerRadius * Mth.sin(centerAngle), 0);

				Vec3 center = new Vec3((inner.x + outer.x) / 2, (inner.y + outer.y) / 2, 0);
				Vec3 normal = center.normalize();

				Vec3 pearlOffset = normal.scale(radius / 2).scale(itemDilaters[j]);
				//	GlStateManager.translate(pearlOffset.x, pearlOffset.y, 0);

				GlStateManager.enableTexture2D();
				GlStateManager.scale(2, 2, 2);
				GlStateManager.translate(pearlOffset.x - 8, pearlOffset.y - 8, 0);
				GlStateManager.color(1f, 1f, 1f, itemDilaters[j]);
				Text.item(pearl.copyWithCount(1), 0, 0);
				GlStateManager.translate(-pearlOffset.x + 8, -pearlOffset.y + 8, 0);

				GlStateManager.translate(0, 0, 20);
				GlStateManager.color(1f, 1f, 1f, itemDilaters[j]);
				//	GlStateManager.scale(2.0, 2.0, 2.0);

				GlStateManager.enableTexture2D();

				List<SpellRing> rings = SpellUtils.getSpellChains(pearl);
				float startAngle = angle + 0.25f;
				float endAngle = angle + anglePerColor - 0.25f;
				float anglePerRing = (endAngle - startAngle) / (rings.size() + 1);
				float size = 10;
				for (int i = 0; i < rings.size(); i++) {
					float currentAngle = startAngle + (i + 1) * anglePerRing;
					double x = Mth.cos(currentAngle);
					double y = Mth.sin(currentAngle);
					Vec3 chainNormal = new Vec3(x, y, 0).normalize();
					Vec3 chainOffset = chainNormal.scale((radius / 2.0) * itemDilaters[j]).add(chainNormal.scale(size).scale(itemDilaters[j]));

					List<SpellRing> allSpellRings = SpellUtils.getAllSpellRings(rings.get(i));
					for (int k = 0; k < allSpellRings.size(); k++) {
						SpellRing ring = allSpellRings.get(k);
						ModuleInstance module = ring.getModule();
						if (module == null) continue;
						Sprite moduleSprite = new Sprite(module.getIconLocation());

						Vec3 moduleVec = chainOffset.add(chainNormal.scale(size * 1.5).scale(k).scale(itemDilaters[j]));

						spritePlate.bind();
						spritePlate.draw(0, (float) moduleVec.x - (size / 2f), (float) moduleVec.y - (size / 2f), size, size);

						moduleSprite.bind();
						moduleSprite.draw(0, (float) moduleVec.x - ((size - 1) / 2f), (float) moduleVec.y - ((size - 1) / 2f), size - 1, size - 1);

						if (k + 1 < allSpellRings.size()) {
							SpellRing linksTo = allSpellRings.get(k + 1);
							ModuleInstance linksToModule = linksTo.getModule();
							if (linksToModule == null) continue;
							Vec3 linksToVec = chainOffset.add(chainNormal.scale(size * 1.5).scale(k + 1).scale(itemDilaters[j]));

							TableModule.drawWire(
									new Vec2d(moduleVec.x, moduleVec.y),
									new Vec2d(linksToVec.x, linksToVec.y),
									TableModule.getColorForModule(module.getModuleType()),
									TableModule.getColorForModule(linksToModule.getModuleType()));
						}
					}
				}

				GlStateManager.translate(-getGuiWidth() / 2.0, -getGuiHeight() / 2.0, 0);
				GlStateManager.popMatrix();

			}
		}

	}

	private void runAnimations() {
		if (colorAnim.getFinished()) {
			colorAnim = new BasicAnimation<>(this, "color");
			colorAnim.setTo(color + 0.25f > 1f ? 0.25f : color + 0.25f);
			colorAnim.setEasing(Easing.linear);
			colorAnim.setDuration(100f);
			ANIMATOR.add(colorAnim);
		}

		if (centerRadiusAnim.getFinished() && heartBeatAnim.getFinished()) {
			heartBeatAnim = new BasicAnimation<>(this, "heartBeatRadius");
			heartBeatAnim.setTo(componentCentralCircle.getSize().getX());
			heartBeatAnim.setFrom(0.0);
			heartBeatAnim.setEasing(Easing.easeOutQuint);
			heartBeatAnim.setDuration(100f);
			ANIMATOR.add(heartBeatAnim);
		}

	}

	private void renderCenteralCircle(Tessellator tess, BufferBuilder bb, double radius) {
		GlStateManager.pushMatrix();

		GlStateManager.enableBlend();

		GlStateManager.disableTexture2D();
		GlStateManager.disableCull();
		GlStateManager.translate(getGuiWidth() / 2.0, getGuiHeight() / 2.0, 0);
		GlStateManager.glLineWidth(2);

		double vertexCount = 100.0;
		double x;
		double y;

		Color transitioningColor = new Color(Color.HSBtoRGB(color, 0.25f, 1f));
		Color color = new Color(transitioningColor.getRed() / 255f, transitioningColor.getGreen() / 255f, transitioningColor.getBlue() / 255f, Mth.clamp(1f - (float) (heartBeatRadius / radius), 0f, 1f));

		bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
		bb.pos(0.0, 0.0, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), 0).endVertex();
		for (int i = 0; i < vertexCount; i++) {
			double angle = i * 2.0 * PI / vertexCount;

			x = Mth.cos((float) angle) * heartBeatRadius;
			y = Mth.sin((float) angle) * heartBeatRadius;

			bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();
		}
		x = Mth.cos((float) (2.0 * PI)) * heartBeatRadius;
		y = Mth.sin((float) (2.0 * PI)) * heartBeatRadius;
		bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();

		tess.draw();

		float[] hsv = new float[3];
		Color.RGBtoHSB(transitioningColor.getRed(), transitioningColor.getGreen(), transitioningColor.getBlue(), hsv);
		hsv[2] *= 1 - lockTransition;
		color = Color.getHSBColor(hsv[0], hsv[1], hsv[2]);
		color = new Color(color.getRed() / 255f, color.getGreen() / 255f, color.getBlue() / 255f, 0.5f);

		bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
		bb.pos(0.0, 0.0, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();
		for (int i = 0; i < vertexCount; i++) {
			double angle = i * 2.0 * PI / vertexCount;

			x = Mth.cos((float) angle) * radius;
			y = Mth.sin((float) angle) * radius;

			bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();
		}
		x = Mth.cos((float) (2.0 * PI)) * radius;
		y = Mth.sin((float) (2.0 * PI)) * radius;
		bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();

		tess.draw();

		// OUTER CIRCLE;
		color = Color.DARK_GRAY;
		bb.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
		//	bb.pos(centerX, centerY, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
		for (int i = 0; i < vertexCount; i++) {
			double angle = i * 2.0 * PI / vertexCount;

			x = Mth.cos((float) angle) * radius;
			y = Mth.sin((float) angle) * radius;

			bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
		}
		x = Mth.cos((float) (2.0 * PI)) * radius;
		y = Mth.sin((float) (2.0 * PI)) * radius;
		bb.pos(y, x, 0.0).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();

		tess.draw();
		GlStateManager.translate(-getGuiWidth() / 2.0, -getGuiHeight() / 2.0, 0);
		GlStateManager.popMatrix();

		renderText(centerText);
	}

	private int getTextY(int lineCount, int lineIndex) {
		int fontH = Minecraft.getInstance().font.lineHeight;
		return (int) (-fontH * (lineCount / 2.0) + lineIndex * fontH);
	}

	private void renderText(String string) {
		if (string == null) return;
		if (string.isEmpty()) return;

		List<FormattedCharSequence> lines = font.split(FormattedText.of(string), 120);
		if (lines.isEmpty()) return;


		GlStateManager.pushMatrix();
		GlStateManager.enableTexture2D();

		GlStateManager.translate(getGuiWidth() / 2.0, getGuiHeight() / 2.0, 0);

		for (int i = 0; i < lines.size(); i++) {
			FormattedCharSequence text = lines.get(i);
			Text.draw(
					text,
					(int) (-Minecraft.getInstance().font.width(text) / 2.0),
					getTextY(lines.size(), i),
					0xFF000000, false);
		}

		float rot1 = Mth.sin(ClientTickHandler.getTicks() / 50f) * 5;
		GlStateManager.rotate(rot1, 0, 0, 1);

		for (int i = 0; i < lines.size(); i++) {
			FormattedCharSequence text = lines.get(i);
			Text.draw(
					text,
					(int) (-Minecraft.getInstance().font.width(text) / 2.0),
					getTextY(lines.size(), i),
					0x2b000000, false);
		}

		GlStateManager.rotate(-rot1, 0, 0, 1);

		float rot2 = Mth.sin(ClientTickHandler.getTicks() / 20f) * 6;
		GlStateManager.rotate(rot2, 0, 0, 1);

		for (int i = 0; i < lines.size(); i++) {
			FormattedCharSequence text = lines.get(i);
			Text.draw(
					text,
					(int) (-Minecraft.getInstance().font.width(text) / 2.0),
					getTextY(lines.size(), i),
					0x21000000, false);
		}

		GlStateManager.rotate(-rot2, 0, 0, 1);
		GlStateManager.translate(-getGuiWidth() / 2.0, -getGuiHeight() / 2.0, 0);

		GlStateManager.popMatrix();
	}
}

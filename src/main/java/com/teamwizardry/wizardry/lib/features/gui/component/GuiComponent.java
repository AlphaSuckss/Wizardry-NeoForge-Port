package com.teamwizardry.wizardry.lib.features.gui.component;

import com.teamwizardry.wizardry.lib.features.animator.Animation;
import com.teamwizardry.wizardry.lib.features.eventbus.EventBus;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A part of a screen, with a place, a size, children and events. */
public abstract class GuiComponent {
	public final EventBus BUS = new EventBus();
	public final ComponentGeometryHandler geometry = new ComponentGeometryHandler(this);
	public final ComponentRenderHandler render = new ComponentRenderHandler(this);
	public final ComponentGuiEventHandler guiEventHandler = new ComponentGuiEventHandler(this);
	public final ComponentClippingHandler clipping = new ComponentClippingHandler(this);
	final List<GuiComponent> children = new ArrayList<>();
	private final Map<String, Object> data = new HashMap<>();
	private final Set<Object> tags = new HashSet<>();
	@Nullable
	private GuiComponent parent;
	private boolean visible = true;
	private boolean invalid;
	private int zIndex;

	protected GuiComponent(int x, int y) {
		this(x, y, 0, 0);
	}

	protected GuiComponent(int x, int y, int width, int height) {
		setPos(new Vec2d(x, y));
		setSize(new Vec2d(width, height));
	}

	public void drawComponent(Vec2d mousePos, float partialTicks) {
	}

	public void add(GuiComponent... components) {
		for (GuiComponent component : components) {
			if (component.parent != null || component == this) throw new IllegalArgumentException("Component already has a parent");
			component.parent = this;
			children.add(component);
		}
	}

	public void add(Animation<?>... animations) {
		render.getAnimator().add(animations);
	}

	public void remove(GuiComponent component) {
		if (children.remove(component)) component.parent = null;
	}

	/** Drops children that are no longer wanted. */
	void clean() {
		children.removeIf(child -> {
			if (child.invalid) child.parent = null;
			return child.invalid;
		});
		children.sort(Comparator.comparingInt(GuiComponent::getZIndex));
	}

	public Collection<GuiComponent> getChildren() {
		return List.copyOf(children);
	}

	@Nullable
	public GuiComponent getParent() {
		return parent;
	}

	public void invalidate() {
		invalid = true;
	}

	public boolean isInvalid() {
		return invalid;
	}

	public boolean isVisible() {
		return visible;
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	public int getZIndex() {
		return zIndex;
	}

	public void setZIndex(int zIndex) {
		this.zIndex = zIndex;
	}

	public Vec2d getPos() {
		return geometry.transform.translate;
	}

	public void setPos(Vec2d pos) {
		geometry.transform.translate = pos;
	}

	public Vec2d getSize() {
		return geometry.size;
	}

	public void setSize(Vec2d size) {
		geometry.size = size;
	}

	public ComponentTransform getTransform() {
		return geometry.transform;
	}

	public boolean getMouseOver() {
		return geometry.mouseOver;
	}

	public Vec2d transformToParentContext(Vec2d pos) {
		return geometry.transform.apply(pos);
	}

	/** @return where this component's corner is in another component, or on the screen for null */
	public Vec2d thisPosToOtherContext(@Nullable GuiComponent other) {
		return thisPosToOtherContext(other, Vec2d.ZERO);
	}

	public Vec2d thisPosToOtherContext(@Nullable GuiComponent other, Vec2d pos) {
		for (GuiComponent component = this; component != null; component = component.parent) pos = component.geometry.transform.apply(pos);
		return other == null ? pos : other.fromScreen(pos);
	}

	public Vec2d otherPosToThisContext(GuiComponent other, Vec2d pos) {
		return other.thisPosToOtherContext(this, pos);
	}

	private Vec2d fromScreen(Vec2d pos) {
		return geometry.transform.applyInverse(parent == null ? pos : parent.fromScreen(pos));
	}

	public Set<Object> getTagList() {
		return tags;
	}

	public Set<Object> getTags() {
		return Set.copyOf(tags);
	}

	public void addTag(Object tag) {
		tags.add(tag);
	}

	public void removeTag(Object tag) {
		tags.remove(tag);
	}

	public boolean hasTag(Object tag) {
		return tags.contains(tag);
	}

	private static String key(Class<?> type, String key) {
		return type.getName() + " " + key;
	}

	public <D> void setData(Class<D> type, String key, D value) {
		data.put(key(type, key), value);
	}

	public void removeData(Class<?> type, String key) {
		data.remove(key(type, key));
	}

	@Nullable
	public <D> D getData(Class<D> type, String key) {
		return type.cast(data.get(key(type, key)));
	}

	public boolean hasData(Class<?> type, String key) {
		return data.containsKey(key(type, key));
	}
}

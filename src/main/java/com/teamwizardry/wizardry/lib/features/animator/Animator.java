package com.teamwizardry.wizardry.lib.features.animator;

import org.jetbrains.annotations.Nullable;
import java.lang.ref.WeakReference;
import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class Animator {
	private static final Set<Animator> ANIMATORS = Collections.newSetFromMap(new WeakHashMap<>());
	private static int ticks;

	private final List<Animation<?>> animations = new ArrayList<>();
	/** The screen it was made for. */
	private final Object owner = currentOwner == null ? null : currentOwner.get();
	@Nullable
	private static WeakReference<Object> currentOwner;

	/** Animators belong to the screen that was made last. */
	public static void setOwner(Object screen) {
		currentOwner = new WeakReference<>(screen);
	}

	/** Stops everything a screen still animates. Nothing of it is left to see, and its world may be gone. */
	public static void stop(Object screen) {
		for (Animator animator : ANIMATORS) if (animator.owner == screen) animator.animations.clear();
	}

	public Animator() {
		ANIMATORS.add(this);
	}

	private static float time() {
		return ticks + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
	}

	public void add(Animation<?>... animations) {
		float time = time();
		for (Animation<?> animation : animations) {
			animation.add(time);
			this.animations.add(animation);
		}
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		ticks++;
	}

	@SubscribeEvent
	public static void render(RenderFrameEvent.Pre event) {
		float time = time();
		for (Animator animator : List.copyOf(ANIMATORS))
			for (Animation<?> animation : List.copyOf(animator.animations)) if (animation.run(time)) animator.animations.remove(animation);
	}
}

package com.teamwizardry.wizardry.api.item.halo;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.function.BiConsumer;

public class HaloInfusionItem {

	private final ItemStack stack;
	private final String nbtName;

	public HaloInfusionItem(ItemStack stack) {
		this.stack = stack;
		this.nbtName = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	public HaloInfusionItem(Item item) {
		this(item, 1);
	}

	public HaloInfusionItem(Item item, int count) {
		this(new ItemStack(item, count));
	}

	public ItemStack getStack() {
		return stack;
	}

	public String getNbtName() {
		return nbtName;
	}

	@OnlyIn(Dist.CLIENT)
	public BiConsumer<Vec3, Level> getRenderer() {
		return HaloInfusionItemRenderers.getHaloRenderer(this);
	}

	public static HaloInfusionItem deserialize(String nbtName) {
		for (HaloInfusionItem haloInfusionItem : HaloInfusionItemRegistry.getItems()) {
			if (haloInfusionItem.getNbtName().equalsIgnoreCase(nbtName)) {
				return haloInfusionItem;
			}
		}
		return HaloInfusionItemRegistry.EMPTY;
	}

	@OnlyIn(Dist.CLIENT)
	public void render(Level world, Vec3 pos) {
		getRenderer().accept(pos, world);
	}
}

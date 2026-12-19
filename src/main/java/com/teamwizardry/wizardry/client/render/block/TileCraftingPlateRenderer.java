package com.teamwizardry.wizardry.client.render.block;

import com.teamwizardry.wizardry.api.block.ICraftingPlateRecipe;
import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.core.renderer.StructureErrorRenderer;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.common.tile.TileCraftingPlate;
import com.teamwizardry.wizardry.crafting.CraftingPlateRecipeManager;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.teamwizardry.wizardry.lib.features.animator.Easing;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpBezier3D;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderHandler;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public class TileCraftingPlateRenderer extends TileRenderHandler<TileCraftingPlate> {
	private final Map<Integer, HoveringStack> hoveringStacks = new HashMap<>();
	private Set<BlockPos> errors = Set.of();
	private int lastCheck = -100;
	@Nullable
	private ICraftingPlateRecipe recipe;
	private ItemStack recipeInput = ItemStack.EMPTY;

	public TileCraftingPlateRenderer(TileCraftingPlate tile) {
		super(tile);
	}

	private void update() {
		ItemStackHandler inventory = tile.realInventory.getHandler();
		for (int i = 0; i < inventory.getSlots(); i++) {
			ItemStack stack = inventory.getStackInSlot(i);
			HoveringStack hovering = hoveringStacks.get(i);
			if (stack.isEmpty()) {
				if (hovering != null) hoveringStacks.remove(i);
			} else if (hovering == null || !ItemStack.isSameItemSameComponents(hovering.stack, stack)) hoveringStacks.put(i, new HoveringStack(stack, tile, 0, 0.5, 0, RandUtil.nextDouble(0, 360)));
		}
	}

	@Override
	public AABB getBounds() {
		// What is wrong with the structure is shown all around it.
		return errors.isEmpty() ? new AABB(tile.getBlockPos()).inflate(9).expandTowards(0, 2, 0) : AABB.INFINITE;
	}

	@Override
	public void render(float partialTicks, int destroyStage, float alpha) {
		int ticks = ClientTickHandler.getTicks();
		boolean newTick = isNewTick();
		if (newTick) update();
		if (ticks - lastCheck >= 10 && tile.getBlockType() instanceof IStructure structure) {
			lastCheck = ticks;
			errors = tile.wasStructureComplete() ? Set.of() : structure.testStructure(tile.getWorld(), tile.getPos());
		}

		ItemStack input = tile.hasInput() ? tile.getInput() : tile.getOutput();
		if (newTick || input != recipeInput) {
			recipe = CraftingPlateRecipeManager.getRecipe(tile.getWorld(), tile.getPos(), input);
			recipeInput = input;
		}
		if (recipe != null) recipe.renderInput(tile.getWorld(), tile.getPos(), input, partialTicks);

		if (!errors.isEmpty()) {
			if (tile.revealStructure) ModStructures.structureManager.draw(ModStructures.CRAFTING_PLATE, tile.getPos(), errors, (float) (Math.sin(ticks / 10.0) + 1) / 10.0f + 0.3f);
			errors.forEach(StructureErrorRenderer::addError);
			return;
		}
		if (newTick && recipe == null && tile.getWorld().isEmptyBlock(tile.getPos().above()) && RandUtil.nextInt(4) == 0)
			LibParticles.CRAFTING_ALTAR_IDLE(tile.getWorld(), Vec3.atLowerCornerWithOffset(tile.getPos(), 0.5, 0.7, 0.5));

		int count = hoveringStacks.size();
		float time = ticks + partialTicks;
		PoseStack pose = new PoseStack();
		for (HoveringStack hovering : hoveringStacks.values()) {
			hovering.move(time);
			pose.pushPose();
			pose.translate(0.5 + hovering.location.x, 1 + hovering.location.y, 0.5 + hovering.location.z);
			pose.scale(0.3f, 0.3f, 0.3f);
			pose.mulPose(Axis.YP.rotationDegrees(hovering.randX + time));
			pose.mulPose(Axis.XP.rotationDegrees(hovering.randY + time));
			pose.mulPose(Axis.ZP.rotationDegrees(hovering.randZ + time));
			GlStateManager.batchItem(hovering.stack, ItemDisplayContext.NONE, GlStateManager.light(), pose);
			pose.popPose();

			if (!newTick) continue;
			if (tile.suckingCooldown <= 0) {
				if (RandUtil.nextInt(Math.max(1, count / 2)) == 0)
					LibParticles.CLUSTER_DRAPE(tile.getWorld(), hovering.location.add(Vec3.atCenterOf(tile.getPos())));
			} else if (RandUtil.nextInt(count) == 0) {
				LibParticles.CRAFTING_ALTAR_CLUSTER_SUCTION(tile.getWorld(), Vec3.atLowerCornerWithOffset(tile.getPos(), 0.5, 0.75, 0.5), new InterpBezier3D(hovering.location, Vec3.ZERO));
			}
		}
		GlStateManager.drawBatch();
	}

	public static class HoveringStack {
		public final ItemStack stack;
		private final TileCraftingPlate tile;
		private final int randX, randY, randZ;
		public double angle;
		public Vec3 location;

		HoveringStack(ItemStack stack, TileCraftingPlate tile, double x, double y, double z, double angle) {
			this.stack = stack;
			this.tile = tile;
			location = new Vec3(x, y, z);
			this.angle = angle;
			randX = RandUtil.nextInt(-1000, 1000);
			randY = RandUtil.nextInt(-1000, 1000);
			randZ = RandUtil.nextInt(-1000, 1000);
			from = to = location;
		}

		private Vec3 from;
		private Vec3 to;
		private Easing easing = Easing.linear;
		private float start;
		private float duration;

		/** From one place above the plate to the next. */
		private void move(float time) {
			if (time < start + duration && time >= start) {
				location = from.lerp(to, easing.invoke((time - start) / duration));
				return;
			}
			IManaCapability cap = tile.getWizardryCap();
			// The more mana the item has, the closer they get.
			double t = cap == null || cap.getMaxMana() <= 0 ? 1 : 1 - cap.getMana() / cap.getMaxMana();
			double radius = RandUtil.nextDouble(5, 8) * t;
			angle += RandUtil.nextDouble(-1.5, 1.5);
			from = location = to;
			to = new Vec3(Mth.cos((float) angle) * radius, (2 + RandUtil.nextFloat() * 7) * t, Mth.sin((float) angle) * radius);
			easing = cap != null && cap.getMana() != 0 ? Easing.easeInQuint : Easing.easeInOutSine;
			start = time;
			duration = (float) Math.max(2, RandUtil.nextDouble(50, 100) * (tile.suckingCooldown <= 0 ? Mth.clamp(t * 2, 0, 1) : t));
		}
	}
}

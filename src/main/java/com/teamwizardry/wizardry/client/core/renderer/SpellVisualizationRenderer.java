package com.teamwizardry.wizardry.client.core.renderer;

import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.item.ICooldownSpellCaster;
import com.teamwizardry.wizardry.api.item.ISpellCaster;
import com.teamwizardry.wizardry.api.spell.IBlockSelectable;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.SpellUtils;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.common.module.effects.vanish.VanishTracker;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Outlines of what the held spell would hit. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class SpellVisualizationRenderer {
	/** What an effect outlines when the spell hits this block. */
	private record Shown(SpellRing ring, @Nullable BlockPos pos, @Nullable Direction face) {
	}

	private static final Map<Shown, List<Vec3>> SHOWN = new HashMap<>();
	private static long shownTick;

	private SpellVisualizationRenderer() {
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (mc.level == null || player == null || player.isInvisible() || VanishTracker.isVanished(player)) return;
		ItemStack hand = player.getMainHandItem();
		if (!(hand.getItem() instanceof ISpellCaster)) return;
		if (hand.getItem() instanceof ICooldownSpellCaster caster && caster.isCoolingDown(mc.level, hand)) return;
		GlStateManager.inWorld(event, () -> draw(player, hand, event.getPartialTick().getGameTimeDeltaPartialTick(false)));
	}

	private static void draw(Player player, ItemStack hand, float partialTicks) {
		Level world = player.level();
		if (player.isShiftKeyDown() && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
			for (SpellRing ring : SpellUtils.getAllSpellRings(hand))
				if (ring.getModule() != null && ring.getModule().getModuleClass() instanceof IBlockSelectable) {
					BlockState state = world.getBlockState(hit.getBlockPos());
					if (!state.isAir()) RenderUtils.drawCubeOutline(world, hit.getBlockPos(), state);
					return;
				}

		if (shownTick != world.getGameTime()) {
			shownTick = world.getGameTime();
			SHOWN.clear();
		}
		for (SpellRing chain : SpellUtils.getSpellChains(hand)) {
			SpellData data = new SpellData();
			data.processEntity(player, true);
			for (SpellRing ring = chain; ring != null && ring.getModule() != null; ring = ring.getChildRing()) {
				if (!(ring.getModule() instanceof ModuleInstanceEffect)) {
					ring.getModule().renderVisualization(world, data, ring, partialTicks);
					continue;
				}
				// Effects look at many blocks, which do not change within a tick.
				SpellRing effect = ring;
				Shown key = new Shown(ring, data.getTargetPos(), data.getFaceHit());
				List<Vec3> edges = SHOWN.get(key);
				if (edges == null) SHOWN.put(key, edges = RenderUtils.record(() -> effect.getModule().renderVisualization(world, data, effect, partialTicks)));
				RenderUtils.drawEdges(edges);
			}
		}
	}
}

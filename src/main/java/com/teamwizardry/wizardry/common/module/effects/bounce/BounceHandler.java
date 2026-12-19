package com.teamwizardry.wizardry.common.module.effects.bounce;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;

/**
 * Keeps the player of this client moving after a bounce. Their movement is decided here, not on the server.
 * <p>
 * Code "borrowed" from Tinker's Construct BounceHandler
 * https://github.com/SlimeKnights/TinkersConstruct/blob/23034cb63e98bba06faf1cdc4074009daf93be1f/src/main/java/slimeknights/tconstruct/library/SlimeBounceHandler.java
 * <p>
 * I don't feel like re-inventing the wheel. Shut up.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public class BounceHandler {

	@Nullable
	private static BounceHandler active;

	private final Player player;
	private int timer;
	private boolean wasInAir;
	private double bounce;
	private int bounceTick;
	private double lastMovX;
	private double lastMovZ;

	private BounceHandler(Player player) {
		this.player = player;
	}

	public static void addBounceHandler(Player player, double bounce) {
		if (active == null || active.player != player) active = new BounceHandler(player);
		if (bounce == 0) return;
		active.bounce = bounce;
		active.bounceTick = player.tickCount;
	}

	@SubscribeEvent
	public static void playerTickPost(PlayerTickEvent.Post event) {
		if (active == null) return;
		if (active.player.isRemoved() || event.getEntity() == active.player && !active.tick()) active = null;
	}

	/** @return false when the player has landed */
	private boolean tick() {
		if (player.isFallFlying()) return true;
		// Landing resets the motion up, so it is set again.
		if (player.tickCount == bounceTick) {
			player.setDeltaMovement(player.getDeltaMovement().with(Direction.Axis.Y, bounce));
			bounceTick = 0;
		}

		Vec3 motion = player.getDeltaMovement();
		if (!player.onGround() && player.tickCount != bounceTick && (lastMovX != motion.x || lastMovZ != motion.z)) {
			double f = 0.91d + 0.025d;
			player.setDeltaMovement(motion.x / f, motion.y, motion.z / f);
			player.hasImpulse = true;
			lastMovX = player.getDeltaMovement().x;
			lastMovZ = player.getDeltaMovement().z;
		}

		if (!wasInAir || !player.onGround()) {
			timer = 0;
			wasInAir = true;
			return true;
		}
		if (timer == 0) timer = player.tickCount;
		return player.tickCount - timer <= 5;
	}
}

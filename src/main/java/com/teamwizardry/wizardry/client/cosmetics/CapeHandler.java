package com.teamwizardry.wizardry.client.cosmetics;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ClientConfigValues;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.common.module.effects.vanish.VanishTracker;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** The cape of the wearer, as a small piece of cloth that hangs, swings and drags through water. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class CapeHandler {
	private static final Map<Player, RenderCape> CAPES = new WeakHashMap<>();

	private CapeHandler() {
	}

	@SubscribeEvent
	public static void onRender(RenderLevelStageEvent event) {
		if (!ClientConfigValues.renderCape || CAPES.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		Vec3 camera = event.getCamera().getPosition();
		float partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		GlStateManager.aroundCamera(event, () -> CAPES.forEach((player, cape) -> {
			if (player.isRemoved() || player.level() != mc.level || cape.shown.isEmpty()) return;
			if (player.isInvisible() || VanishTracker.isVanished(player) || player.isFallFlying() || player.isSleeping()) return;
			if (player == event.getCamera().getEntity() && !event.getCamera().isDetached()) return;
			if (!event.getFrustum().isVisible(player.getBoundingBox().inflate(1.5))) return;
			cape.render(player, camera, partialTicks);
		}));
	}

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.isPaused()) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		for (Player player : mc.level.players()) {
			ItemStack shown = BaublesSupport.getShownCape(player);
			RenderCape cape = CAPES.get(player);
			if (cape == null) {
				if (shown.isEmpty()) continue;
				CAPES.put(player, cape = RenderCape.create());
			}
			if (shown != cape.shown) {
				cape.shown = shown;
				if (!shown.isEmpty()) cape.texture = getTexture(player, shown);
			}
			// Nobody sees the cloth move from far away.
			if (!shown.isEmpty()) cape.update(player, player.distanceToSqr(camera) < 64 * 64);
		}
	}

	private static ResourceLocation getTexture(Player player, ItemStack cape) {
		ResourceLocation own = Wizardry.location("textures/capes/cape_" + player.getUUID().toString().replace("-", "") + ".png");
		if (Minecraft.getInstance().getResourceManager().getResource(own).isPresent()) return own;
		UUID uuid = NBTHelper.getUniqueId(NBTHelper.getNBT(cape), "uuid");
		return Wizardry.location("textures/capes/cape_normal_" + (uuid == null ? 3 : new RandUtilSeed(uuid.hashCode()).nextInt(1, 4)) + ".png");
	}

	private static final class RenderCape {
		private static final double SKIP_RANGE = 4 * 4;
		private static final int ITERATIONS = 11;
		private static final double DELTA_TIME = 0.0052;
		private static final double GRAVITY = -2800;
		private static final double FLUID_FORCE = -100;
		private static final int HEIGHT = 8;
		private static final int WIDTH = 4;

		private final List<Point> points;
		private final List<Vertex[]> quads;
		private double posX, posY, posZ;
		private ItemStack shown = ItemStack.EMPTY;
		private ResourceLocation texture;

		private RenderCape(List<Point> points, List<Vertex[]> quads) {
			this.points = points;
			this.quads = quads;
		}

		private static RenderCape create() {
			List<Point> points = new ArrayList<>();
			List<Vertex[]> quads = new ArrayList<>();
			double scale = 2 / 16.0;
			int columns = WIDTH + 1;
			for (int y = 0; y <= HEIGHT; y++) {
				for (int x = 0; x <= WIDTH; x++) {
					List<Constraint> constraints = new ArrayList<>();
					double mass = 1;
					if (y == 0 || y == 1 && (x == 0 || x == WIDTH)) {
						mass = 0;
						constraints.add(new Pin(-(x - WIDTH * 0.5) * scale, -y * scale));
					}
					if (y > 0 || x > 0) {
						double t = (double) y / HEIGHT;
						if (mass != 0 || y > 0) mass = 1 - t * 0.1;
						if (x > 0) constraints.add(new Link(points.getLast(), scale * (1 + t * 0.1), 1));
						if (y > 0) constraints.add(new Link(points.get(x + (y - 1) * columns), scale, 2 - 0.05 * t));
					}
					constraints.add(RenderCape::collide);
					points.add(new Point(mass, constraints));
					if (x > 0 && y > 0) quads.add(new Vertex[]{
							vertex(points, x - 1, y - 1), vertex(points, x - 1, y), vertex(points, x, y), vertex(points, x, y - 1)
					});
				}
			}
			return new RenderCape(points, quads);
		}

		private static Vertex vertex(List<Point> points, int x, int y) {
			return new Vertex(points.get(x + y * (WIDTH + 1)), x / (float) WIDTH, y / (float) HEIGHT);
		}

		private void update(Player player, boolean near) {
			double dx = player.getX() - posX;
			double dy = player.getY() - posY;
			double dz = player.getZ() - posZ;
			if (dx * dx + dy * dy + dz * dz > SKIP_RANGE || !near) for (Point point : points) point.shift(dx, dy, dz);
			posX = player.getX();
			posY = player.getY();
			posZ = player.getZ();

			if (!near) return;

			for (Point point : points) point.update(player.level());
			for (int i = 0; i < ITERATIONS; i++)
				for (int j = points.size(); j-- > 0; )
					for (Constraint constraint : points.get(j).constraints) constraint.resolve(player, points.get(j));
		}

		private void render(Player player, Vec3 camera, float delta) {
			BlockPos pos = BlockPos.containing(player.getEyePosition());
			Level level = player.level();
			int light = Math.max(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken());
			float brightness = Math.max(0.1f, LightTexture.getBrightness(level.dimensionType(), Math.max(0, light)));

			GlStateManager.disableCull();
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			GlStateManager.color(brightness, brightness, brightness, 1);
			GlStateManager.bindTexture(texture);
			Tessellator tessellator = Tessellator.getInstance();
			BufferBuilder buffer = tessellator.getBuffer();
			buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			buffer.setTranslation(-camera.x, -camera.y, -camera.z);
			for (Vertex[] quad : quads) {
				Vec3 a = quad[0].point.at(delta), b = quad[1].point.at(delta), c = quad[2].point.at(delta), d = quad[3].point.at(delta);
				Vec3 normal = c.subtract(a).cross(d.subtract(b)).normalize();
				float shade = (float) (0.65 + 0.35 * Math.min(1, Math.abs(normal.x * 0.4 + normal.z * 0.6) + Math.abs(normal.y)));
				Vec3[] corners = {a, b, c, d};
				for (int i = 0; i < 4; i++)
					buffer.pos(corners[i].x, corners[i].y, corners[i].z).tex(quad[i].u, quad[i].v).color(shade, shade, shade, 1f).endVertex();
			}
			tessellator.draw();
			GlStateManager.color(1, 1, 1, 1);
			GlStateManager.enableCull();
		}

		private static double back(Player player, double offset) {
			// The cape is worn in the chest slot, so there is never armor under it.
			return offset;
		}

		/** Keeps the cloth behind the body. */
		private static void collide(Player player, Point point) {
			double yaw = Math.toRadians(player.yBodyRot) - Math.PI / 2;
			double dx = Math.cos(yaw);
			double dz = Math.sin(yaw);
			double relX = point.x - player.getX();
			double relY = point.y - player.getY() - 0.56;
			double relZ = point.z - player.getZ();
			double dy = 0;
			double dist;
			double amount;
			if (player.isCrouching()) {
				dist = back(player, 0.45);
				relX -= dx * dist;
				relZ -= dz * dist;
				dy = 0.52;
				double length = Math.sqrt(1 + dy * dy);
				double behind = (point.x - player.getX()) * dx / length + (point.z - player.getZ()) * dz / length;
				dx /= length;
				dy /= length;
				dz /= length;
				amount = (Mth.clamp(-behind, -0.5, -0.4) + 0.5) / 0.1;
			} else {
				dist = back(player, 0.14);
				double side = relX * Math.cos(yaw + Math.PI / 2) + relZ * Math.sin(yaw + Math.PI / 2);
				amount = 1 - (Mth.clamp(Math.abs(side), 0.24, 0.36) - 0.24) / (0.36 - 0.24);
				relX -= dx * dist;
				relZ -= dz * dist;
			}
			double depth = dx * relX + dy * relY + dz * relZ;
			if (depth >= 0) return;
			point.x -= dx * depth * amount;
			point.y -= dy * depth * amount;
			point.z -= dz * depth * amount;
		}
	}

	private record Vertex(Point point, float u, float v) {
	}

	private interface Constraint {
		void resolve(Player player, Point point);
	}

	/** Holds a point at the shoulders. */
	private record Pin(double x, double y) implements Constraint {
		@Override
		public void resolve(Player player, Point point) {
			double yaw = Math.toRadians(player.yBodyRot);
			double height = player.isCrouching() ? 1.15 : 1.38;
			double back = player.isCrouching() ? 0.135 : 0.14;
			point.x = player.getX() + Math.cos(yaw) * x + Math.cos(yaw - Math.PI / 2) * back;
			point.y = player.getY() + height + y;
			point.z = player.getZ() + Math.sin(yaw) * x + Math.sin(yaw - Math.PI / 2) * back;
		}
	}

	/** Keeps two points the same distance apart. */
	private record Link(Point other, double length, double strength) implements Constraint {
		@Override
		public void resolve(Player player, Point point) {
			double dx = point.x - other.x;
			double dy = point.y - other.y;
			double dz = point.z - other.z;
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			double d = dist * (point.mass + other.mass);
			double diff = (d < 1e-6 ? length / 2 : (dist - length) / d) * strength;
			point.shift2(-dx * diff * point.mass, -dy * diff * point.mass, -dz * diff * point.mass);
			other.shift2(dx * diff * other.mass, dy * diff * other.mass, dz * diff * other.mass);
		}
	}

	private static final class Point {
		private final double mass;
		private final List<Constraint> constraints;
		private double x, y, z, lastX, lastY, lastZ;

		private Point(double mass, List<Constraint> constraints) {
			this.mass = mass;
			this.constraints = constraints;
		}

		private void shift(double dx, double dy, double dz) {
			shift2(dx, dy, dz);
			lastX += dx;
			lastY += dy;
			lastZ += dz;
		}

		private void shift2(double dx, double dy, double dz) {
			x += dx;
			y += dy;
			z += dz;
		}

		private void update(Level level) {
			double force = level.getFluidState(BlockPos.containing(x, y, z)).isEmpty() ? RenderCape.GRAVITY : RenderCape.FLUID_FORCE;
			double newX = x + (x - lastX) * 0.75;
			double newY = y + (y - lastY) * 0.75 + force * 0.5 * RenderCape.DELTA_TIME * RenderCape.DELTA_TIME;
			double newZ = z + (z - lastZ) * 0.75;
			lastX = x;
			lastY = y;
			lastZ = z;
			x = newX;
			y = newY;
			z = newZ;
		}

		private Vec3 at(float delta) {
			return new Vec3(Mth.lerp(delta, lastX, x), Mth.lerp(delta, lastY, y), Mth.lerp(delta, lastZ, z));
		}
	}
}

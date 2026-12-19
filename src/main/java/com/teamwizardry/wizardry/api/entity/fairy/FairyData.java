package com.teamwizardry.wizardry.api.entity.fairy;

import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.mana.CustomManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.lwjgl.opengl.GL11.GL_ONE;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;

public class FairyData implements NBTSerializable<CompoundTag> {

	public boolean wasTamperedWith = false;

	public Color primaryColor = ColorUtils.generateRandomColor();

	public Color secondaryColor = ColorUtils.generateRandomColor();

	public int age = RandUtil.nextInt(100, 500);

	public boolean isDepressed = false;

	public final List<SpellRing> infusedSpell = new ArrayList<>();

	@Nullable
	public UUID owner = null;

	public final IManaCapability handler = new CustomManaCapability(1000, 1000, 0, 0);

	private int lastStep;

	public FairyData() {
	}

	public FairyData(boolean wasTamperedWith, Color primaryColor, Color secondaryColor, int age, boolean isDepressed, List<SpellRing> infusedSpell, @Nullable UUID owner, IManaCapability handler) {
		this.wasTamperedWith = wasTamperedWith;
		this.primaryColor = primaryColor;
		this.secondaryColor = secondaryColor;
		this.age = age;
		this.isDepressed = isDepressed;
		this.infusedSpell.clear();
		this.infusedSpell.addAll(infusedSpell);
		this.owner = owner;
		this.handler.deserializeNBT(handler.serializeNBT());
	}

	@Nullable
	public static FairyData deserialize(CompoundTag compound) {
		if (compound == null) return null;
		FairyData fairyData = new FairyData();
		fairyData.deserializeNBT(compound);
		return fairyData;
	}

	/** Draws the fairy. The origin is where the current matrix is in the world. */
	public void render(Level world, Vec3 pos, Vec3 prevPos, Vec3 origin) {
		if (!wasTamperedWith && !isDepressed) {
			// Often enough to look like it moves, but not in every frame.
			int step = (int) ((ClientTickHandler.getTicks() + ClientTickHandler.getPartialTicks()) * 3);
			if (step == lastStep) return;
			lastStep = step;

			LibParticles.FAIRY_HEAD(world, pos.add(0, 0.25, 0), primaryColor);

			ParticleBuilder glitter = new ParticleBuilder(age / 2);
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.setAlphaFunction(new InterpFloatInOut(0.2f, 1f));

			if (RandUtil.nextInt(3) == 0)
				ParticleSpawner.spawn(glitter, world, new StaticInterp<>(pos), 1, 0, (i, build) -> {
					build.setMotion(new Vec3(RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01), RandUtil.nextDouble(-0.01, 0.01)));
					if (RandUtil.nextBoolean())
						build.setColor(primaryColor);
					else build.setColor(secondaryColor);
					if (isDepressed) {
						build.setCollision(true);
						build.enableMotionCalculation();
						build.setAcceleration(new Vec3(0, -0.005, 0));
					}
				});
		} else {

			{
				GlStateManager.pushMatrix();

				GlStateManager.translate(pos.x - origin.x, pos.y - origin.y, pos.z - origin.z);


				GlStateManager.enableDepth();
				GlStateManager.disableCull();
				GlStateManager.enableBlend();
				GlStateManager.blendFunc(GL_SRC_ALPHA, GL_ONE);
				GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
				GlStateManager.color(1, 1, 1, 1);
				GlStateManager.disableTexture2D();


				GlStateManager.pushMatrix();
				GlStateManager.faceCamera();

				Tessellator tessellator = Tessellator.getInstance();
				BufferBuilder bb = tessellator.getBuffer();

				double radius = 0.1;
				Color color = primaryColor;

				bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
				for (int i = 0; i <= 50; i++) {
					double x = radius * Mth.cos((float) ((i / 50.0) * Math.PI * 2));

					double z = radius * Mth.sin((float) ((i / 50.0) * Math.PI * 2));

					bb.pos(x, z, 0).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
				}
				tessellator.draw();

				GlStateManager.popMatrix();


				bb.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);

				Vec3 sub = pos.subtract(prevPos).scale(-1).add(0, 0.2, 0).scale(3);
				Vec3 posCross = sub.cross(new Vec3(0, 1, 0)).normalize();
				Vec3 posPerp = posCross.cross(sub).normalize().scale(radius - 0.2);

				Vec3 vec1 = posPerp;
				Vec3 vec2 = posPerp.scale(-1);
				bb.pos(sub.x, sub.y, sub.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
				bb.pos(vec1.x, vec1.y, vec1.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
				bb.pos(vec2.x, vec2.y, vec2.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();

				Vec3 vec3 = posCross.scale(radius);
				Vec3 vec4 = posCross.scale(-1).scale(radius);
				bb.pos(sub.x, sub.y, sub.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
				bb.pos(vec3.x, vec3.y, vec3.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();
				bb.pos(vec4.x, vec4.y, vec4.z).color(color.getRed(), color.getGreen(), color.getBlue(), 255).endVertex();

				tessellator.draw();

				GlStateManager.pushMatrix();
				GlStateManager.faceCamera();


				int sections = 50;
				float epsilon = 2 * (float) Math.PI / sections;

				double innerRadius = radius;
				double outerRadius = radius + 0.01;
				Color inner = primaryColor;
				Color outer = new Color(primaryColor.getRed(), primaryColor.getGreen(), primaryColor.getBlue(), 0);
				bb.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
				for (int i = 0; i <= sections; i++) {
					float angle = i * epsilon;
					float nextAngle = (i + 1) * epsilon;

					float x1 = (float) (Mth.cos(angle) * innerRadius);
					float y1 = (float) (Mth.sin(angle) * innerRadius);

					float x2 = (float) (Mth.cos(nextAngle) * outerRadius);
					float y2 = (float) (Mth.sin(nextAngle) * outerRadius);

					bb.pos(x1, y1, 0).color(inner.getRed(), inner.getGreen(), inner.getBlue(), inner.getAlpha()).endVertex();
					bb.pos(x2, y2, 0).color(outer.getRed(), outer.getGreen(), outer.getBlue(), outer.getAlpha()).endVertex();
				}
				tessellator.draw();

				radius = 0.2;
				color = secondaryColor;

				GlStateManager.translate(0, 0, 0.01);
				bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
				bb.pos(0, 0, 0).color(color.getRed(), color.getGreen(), color.getBlue(), 100).endVertex();
				for (int i = 0; i <= 50; i++) {
					double x = radius * Mth.cos((float) ((i / 50.0) * Math.PI * 2));

					double z = radius * Mth.sin((float) ((i / 50.0) * Math.PI * 2));

					bb.pos(x, z, 0).color(color.getRed(), color.getGreen(), color.getBlue(), 0).endVertex();
				}
				tessellator.draw();
				GlStateManager.translate(0, 0, -0.01);
				GlStateManager.disableBlend();
				GlStateManager.enableTexture2D();

				GlStateManager.enableDepth();
				GlStateManager.popMatrix();

				GlStateManager.popMatrix();
			}
		}
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();

		compound.putBoolean("tampered_with", wasTamperedWith);
		compound.putInt("primary_color", primaryColor.getRGB());
		compound.putInt("secondary_color", secondaryColor.getRGB());
		compound.putInt("age", age);
		compound.putBoolean("depressed", isDepressed);

		if (owner != null)
			NBTHelper.setUniqueId(compound, "owner_id", owner);

		NBTHelper.setCompoundTag(compound, "mana_capability", handler.serializeNBT());

		ListTag list = new ListTag();
		for (SpellRing chain : infusedSpell) {
			list.add(chain.serializeNBT());
		}
		NBTHelper.setTagList(compound, "infused_spell", list);

		return compound;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		if (nbt == null) return;

		wasTamperedWith = NBTHelper.getBoolean(nbt, "tampered_with", wasTamperedWith);

		isDepressed = NBTHelper.getBoolean(nbt, "depressed", isDepressed);

		primaryColor = new Color(NBTHelper.getInteger(nbt, "primary_color", 0xFFFFFF));

		secondaryColor = new Color(NBTHelper.getInteger(nbt, "secondary_color", 0xFFFFFF));

		age = NBTHelper.getInteger(nbt, "age", age);

		owner = NBTHelper.getUniqueId(nbt, "owner_id");

		if (nbt.contains("mana_capability"))
			handler.deserializeNBT(NBTHelper.getCompoundTag(nbt, "mana_capability"));

		infusedSpell.clear();
		ListTag list = NBTHelper.getTagList(nbt, "infused_spell", Tag.TAG_COMPOUND);
		if (list != null) {
			for (Tag base : list) {
				if (base instanceof CompoundTag) {
					CompoundTag compound = (CompoundTag) base;

					SpellRing ring = SpellRing.deserializeRing(compound);
					infusedSpell.add(ring);
				}
			}
		}
	}
}

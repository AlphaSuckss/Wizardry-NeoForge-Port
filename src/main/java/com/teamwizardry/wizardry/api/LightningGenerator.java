package com.teamwizardry.wizardry.api;

import com.teamwizardry.wizardry.lib.features.math.interpolate.InterpFunction;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpLine;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.api.util.TreeNode;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;

/**
 * Created by Demoniaque.
 */
public class LightningGenerator
{
	public static final int POINTS_PER_DIST = 3;
	public static final float ANGLE_OFFSET = 22.5f;
	public static final float ANGLE_OFFSET_RADS = (float)Math.toRadians(ANGLE_OFFSET);
	public static final int MAX_BRANCHES = 2;

	public static TreeNode<Vec3> generate(RandUtilSeed rand, Vec3 from, Vec3 to, double offshootRange)
	{
		TreeNode<Vec3> root = new TreeNode<>(from);
		
		generateOffshoot(rand, root, to, offshootRange, MAX_BRANCHES);
		
		return root;
	}
	
	private static TreeNode<Vec3> generateOffshoot(RandUtilSeed rand, TreeNode<Vec3> from, Vec3 to, double offshootRange, int numBranchesLeft)
	{
		if (numBranchesLeft < 0)
			return from;
		
		TreeNode<Vec3> bolt = from;

		InterpFunction<Vec3> interp = new InterpLine(from.getData(), to);
		ArrayList<Float> points = new ArrayList<>();

		double dist = to.subtract(from.getData()).length();
		
		points.add(1f);
		for (int i = 0; i < dist * POINTS_PER_DIST; i++)
			points.add(rand.nextFloat());

		Collections.sort(points);

		for (float point : points)
		{
			float pitchOff = rand.nextFloat(-ANGLE_OFFSET_RADS, ANGLE_OFFSET_RADS);
			float yawOff = rand.nextFloat(-ANGLE_OFFSET_RADS, ANGLE_OFFSET_RADS);
			Vec3 newPoint = interp.get(point);
			
			Vec3 diff = newPoint.subtract(bolt.getData());
			if (diff.lengthSqr() < 1e-6) continue;
			Vec3 norm = diff.normalize();
			Vec3 dir = norm.xRot(pitchOff).yRot(yawOff).normalize();
			
			newPoint = dir.scale(norm.dot(diff) / norm.dot(dir)).add(bolt.getData());
			
			bolt = bolt.addChild(new TreeNode<>(newPoint));
			while (rand.nextInt(10) == 0)
			{
				double scale = rand.nextDouble(offshootRange/2, offshootRange);
				float pitch = rand.nextFloat(ANGLE_OFFSET_RADS/2, 3*ANGLE_OFFSET_RADS/2) * (rand.nextBoolean() ? 1 : -1);
				float yaw = rand.nextFloat(ANGLE_OFFSET_RADS/2, 3*ANGLE_OFFSET_RADS/2) * (rand.nextBoolean() ? 1 : -1);
				Vec3 newTo = bolt.getData().subtract(from.getData()).xRot(pitch).yRot(yaw).normalize().scale(scale).add(bolt.getData());
				LightningGenerator.generateOffshoot(rand, bolt, newTo, scale, numBranchesLeft-1);
			}
		}
		return from;
	}
}

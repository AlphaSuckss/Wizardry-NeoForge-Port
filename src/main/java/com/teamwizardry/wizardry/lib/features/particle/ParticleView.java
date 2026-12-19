package com.teamwizardry.wizardry.lib.features.particle;

import net.minecraft.client.Camera;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Where the camera is in this frame, and what it can see. */
public final class ParticleView {
	public final Vector3f right;
	public final Vector3f up;
	final double x, y, z;
	final FrustumIntersection frustum;

	ParticleView(Camera camera, Matrix4f modelView, Matrix4f projection) {
		right = camera.rotation().transform(new Vector3f(1, 0, 0));
		up = camera.rotation().transform(new Vector3f(0, 1, 0));
		x = camera.getPosition().x;
		y = camera.getPosition().y;
		z = camera.getPosition().z;
		frustum = new FrustumIntersection(new Matrix4f(projection).mul(modelView));
	}
}

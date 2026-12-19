package com.teamwizardry.wizardry.lib.gl;

public final class Tessellator {
	private static final Tessellator INSTANCE = new Tessellator();
	private final BufferBuilder buffer = new BufferBuilder();

	private Tessellator() {
	}

	public static Tessellator getInstance() {
		return INSTANCE;
	}

	public BufferBuilder getBuffer() {
		return buffer;
	}

	public void draw() {
		buffer.draw();
	}
}

package com.teamwizardry.wizardry.lib.features.math;

public class Vec2d {
	public static final Vec2d ZERO = new Vec2d(0, 0);

	public final double x;
	public final double y;

	public Vec2d(double x, double y) {
		this.x = x;
		this.y = y;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	public float getXf() {
		return (float) x;
	}

	public float getYf() {
		return (float) y;
	}

	public int getXi() {
		return (int) x;
	}

	public int getYi() {
		return (int) y;
	}

	public Vec2d add(Vec2d o) {
		return new Vec2d(x + o.x, y + o.y);
	}

	public Vec2d add(double ox, double oy) {
		return new Vec2d(x + ox, y + oy);
	}

	public Vec2d sub(Vec2d o) {
		return new Vec2d(x - o.x, y - o.y);
	}

	public Vec2d sub(double ox, double oy) {
		return new Vec2d(x - ox, y - oy);
	}

	public Vec2d subtract(Vec2d o) {
		return sub(o);
	}

	public Vec2d mul(double f) {
		return new Vec2d(x * f, y * f);
	}

	public Vec2d mul(Vec2d o) {
		return new Vec2d(x * o.x, y * o.y);
	}

	public Vec2d divide(double f) {
		return new Vec2d(x / f, y / f);
	}

	public double dot(Vec2d o) {
		return x * o.x + y * o.y;
	}

	public double length() {
		return Math.sqrt(x * x + y * y);
	}

	public double lengthSquared() {
		return x * x + y * y;
	}

	public Vec2d normalize() {
		double l = length();
		return l < 1.0E-8 ? ZERO : divide(l);
	}

	public double squareDist(Vec2d o) {
		return sub(o).lengthSquared();
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Vec2d v && v.x == x && v.y == y;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(x) * 31 + Double.hashCode(y);
	}

	@Override
	public String toString() {
		return "(" + x + ", " + y + ")";
	}
}

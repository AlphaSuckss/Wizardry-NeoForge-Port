package com.teamwizardry.wizardry.lib.features.sprite;

public interface ISprite {
	void bind();

	void draw(int frame, float x, float y, float width, float height);

	int getWidth();

	int getHeight();
}

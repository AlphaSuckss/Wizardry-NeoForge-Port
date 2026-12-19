package com.teamwizardry.wizardry.lib.features.animator.animations;

import com.teamwizardry.wizardry.lib.features.animator.Easing;

public record Keyframe(float time, Object value, Easing easing) {
}

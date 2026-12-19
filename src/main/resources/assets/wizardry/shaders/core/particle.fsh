#version 150

#moj_import <minecraft:fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in float vertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.00392) {
        discard;
    }
    // Fade out in fog rather than taking its colour, or additive particles would light the fog up.
    fragColor = vec4(color.rgb, color.a * linear_fog_fade(vertexDistance, FogStart, FogEnd));
}

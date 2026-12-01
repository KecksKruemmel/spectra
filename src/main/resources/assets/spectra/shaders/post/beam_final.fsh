#version 330
#extension GL_ARB_separate_shader_objects : require

// Last pass: adds the bloom and applies a light colour grade with a soft vignette.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D BloomSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    color += texture(BloomSampler, texCoord).rgb * Misc.z * 1.4;
    // soft shoulder so strong light rolls off instead of clipping
    color = color / (1.0 + max(color - 0.8, 0.0) * 0.55);

    float grade = Misc.w;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(vec3(luma), color, 1.0 + 0.18 * grade);
    color = (color - 0.5) * (1.0 + 0.08 * grade) + 0.5;
    vec2 centered = texCoord - 0.5;
    color *= 1.0 - grade * 0.45 * dot(centered, centered);
    fragColor = vec4(color, 1.0);
}

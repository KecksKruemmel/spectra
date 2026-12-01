#version 330
#extension GL_ARB_separate_shader_objects : require

// Bloom, pass 1: keeps only the brightest parts of the scene. The sky is left out.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    if (isSky(texture(DepthSampler, texCoord).r)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    float peak = max(color.r, max(color.g, color.b));
    fragColor = vec4(color * smoothstep(0.72, 1.0, peak), 1.0);
}

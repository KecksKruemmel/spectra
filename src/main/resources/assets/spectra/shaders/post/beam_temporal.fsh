#version 330
#extension GL_ARB_separate_shader_objects : require

// Accumulates the noisy light buffer over several frames. Every pixel is reprojected into the previous frame and
// blended with what was stored there; the history is clamped to the range of the current neighbourhood so moving
// objects do not leave trails.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D HistorySampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 current = texture(InSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    if (isSky(depth)) {
        fragColor = vec4(current, 1.0);
        return;
    }
    vec2 texel = 1.0 / InSize;
    vec3 lo = current;
    vec3 hi = current;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec3 neighbour = texture(InSampler, texCoord + vec2(x, y) * texel * 1.5).rgb;
            lo = min(lo, neighbour);
            hi = max(hi, neighbour);
        }
    }
    vec3 world = viewToWorld(viewFromDepth(texCoord, depth));
    vec4 clip = PrevViewProj * vec4(world + CamDelta.xyz, 1.0);
    vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
    bool valid = clip.w > 0.001 && CamDelta.w < 0.5 && all(greaterThan(uv, vec2(0.0))) && all(lessThan(uv, vec2(1.0)));
    if (!valid) {
        fragColor = vec4(current, 1.0);
        return;
    }
    vec3 history = clamp(texture(HistorySampler, uv).rgb, lo - 0.03, hi + 0.03);
    fragColor = vec4(mix(history, current, 0.14), 1.0);
}

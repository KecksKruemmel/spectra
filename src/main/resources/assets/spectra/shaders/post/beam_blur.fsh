#version 330
#extension GL_ARB_separate_shader_objects : require

// Pass 2 and 3: blurs the light buffer along one axis. Neighbours at a very different depth are ignored so that
// light does not leak over edges.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BlurConfig {
    vec2 BlurDir;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    float centerDepth = texture(DepthSampler, texCoord).r;
    if (isSky(centerDepth)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    float centerDistance = length(viewFromDepth(texCoord, centerDepth));
    vec2 step = BlurDir / InSize;
    vec3 sum = texture(InSampler, texCoord).rgb * 0.2;
    float weightSum = 0.2;
    for (int i = -6; i <= 6; i++) {
        if (i == 0) {
            continue;
        }
        vec2 uv = texCoord + step * float(i) * 1.5;
        float d = texture(DepthSampler, uv).r;
        if (isSky(d)) {
            continue;
        }
        float distanceDiff = abs(length(viewFromDepth(uv, d)) - centerDistance);
        float weight = exp(-float(i * i) / 24.0) * exp(-distanceDiff * 6.0);
        sum += texture(InSampler, uv).rgb * weight;
        weightSum += weight;
    }
    fragColor = vec4(sum / weightSum, 1.0);
}

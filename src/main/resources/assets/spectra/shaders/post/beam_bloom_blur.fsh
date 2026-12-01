#version 330
#extension GL_ARB_separate_shader_objects : require

// Bloom, pass 2 and 3: wide gaussian blur along one axis.

uniform sampler2D InSampler;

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
    vec2 step = BlurDir / InSize * 3.0;
    vec3 sum = texture(InSampler, texCoord).rgb * 0.16;
    float weightSum = 0.16;
    for (int i = 1; i <= 8; i++) {
        float weight = exp(-float(i * i) / 24.0);
        sum += (texture(InSampler, texCoord + step * float(i)).rgb + texture(InSampler, texCoord - step * float(i)).rgb) * weight;
        weightSum += 2.0 * weight;
    }
    fragColor = vec4(sum / weightSum, 1.0);
}

#version 330
#extension GL_ARB_separate_shader_objects : require

// Last pass: adds the blurred light to the scene, tinted by the surface colour, plus a faint shaft of light around
// each beam.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D LightSampler;
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Closest approach between the view ray and a beam segment.
vec3 beamHaze(vec3 rayDir, float maxDistance) {
    vec3 sum = vec3(0.0);
    int count = int(Params.z);
    for (int i = 0; i < count; i++) {
        vec3 a = SegA[i].xyz;
        vec3 ab = SegB[i].xyz - a;
        float abLen2 = dot(ab, ab);
        if (abLen2 < 0.0001) {
            continue;
        }
        float rdAb = dot(rayDir, ab);
        float rdA = dot(rayDir, a);
        float abA = dot(ab, a);
        float denom = abLen2 - rdAb * rdAb;
        if (denom < 0.0001) {
            continue;
        }
        float s = clamp((rdAb * rdA - abA) / denom, 0.0, 1.0);
        float t = rdA + s * rdAb;
        if (t < 0.0 || t > maxDistance) {
            continue;
        }
        float gap = length(a + ab * s - rayDir * t);
        sum += SegColors[i].rgb * SegA[i].w * exp(-gap * gap * 9.0) * 0.16;
    }
    return sum;
}

void main() {
    vec4 scene = texture(InSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    float mode = Quality.w;
    if (mode >= 0.5) {
        fragColor = texture(LightSampler, texCoord);
        if (mode >= 2.5) {
            fragColor = vec4(fract(viewToWorld(viewFromDepth(texCoord, depth))), 1.0);
        }
        return;
    }

    bool sky = isSky(depth);
    vec3 farView = viewFromDepth(texCoord, Misc.x > 0.5 ? 0.0001 : 0.9999);
    vec3 rayDir = normalize((InvView * vec4(normalize(farView), 0.0)).xyz);
    float surfaceDistance = sky ? 4096.0 : length(viewFromDepth(texCoord, depth));

    vec3 albedo = clamp(scene.rgb * 2.0, 0.05, 1.0);
    vec3 light = texture(LightSampler, texCoord).rgb * 4.0;
    vec3 haze = Params.z > 0.5 ? beamHaze(rayDir, surfaceDistance) : vec3(0.0);
    fragColor = vec4(scene.rgb + albedo * light + haze, 1.0);
}

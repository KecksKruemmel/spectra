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

// Darkens corners and creases by checking how much geometry sits in front of nearby samples.
float ambientOcclusion(vec3 viewPos, vec2 pixel) {
    float strength = Misc.y;
    if (strength <= 0.0) {
        return 1.0;
    }
    float occluded = 0.0;
    float radius = 0.7;
    for (int i = 0; i < 8; i++) {
        float angle = (float(i) + fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))))) * 0.785398 * 3.0;
        vec3 offset = vec3(cos(angle), sin(angle), 0.0) * radius * (0.35 + 0.65 * float(i + 1) / 8.0);
        vec2 uv;
        if (!project(viewPos + offset, uv)) {
            continue;
        }
        float sampleDepth = texture(DepthSampler, uv).r;
        if (isSky(sampleDepth)) {
            continue;
        }
        float gap = (-viewPos.z) - (-viewFromDepth(uv, sampleDepth).z) - offset.z;
        if (gap > 0.04 && gap < radius) {
            occluded += 1.0 - gap / radius;
        }
    }
    return 1.0 - strength * occluded / 8.0;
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
    float ao = sky ? 1.0 : ambientOcclusion(viewFromDepth(texCoord, depth), gl_FragCoord.xy);
    fragColor = vec4(scene.rgb * ao + albedo * light + haze, 1.0);
}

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

float hash21(vec2 p) {
    p = fract(p * vec2(233.34, 851.73));
    p += dot(p, p + 23.45);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x), mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Patches of standing water on flat ground; wetter weather makes them larger.
float puddleMask(vec2 xz, float amount) {
    float n = valueNoise(xz * 0.32) * 0.65 + valueNoise(xz * 1.3 + 17.0) * 0.35;
    return smoothstep(0.66 - amount * 0.22, 0.74 - amount * 0.22, n);
}

// Light shafts: marches from the pixel towards the sun and collects the sky it can see on the way.
vec3 sunShafts(vec2 uv, float jitter) {
    if (Fx2.x <= 0.0 || Fx2.z <= 0.0) {
        return vec3(0.0);
    }
    vec3 sunView = (View * vec4(SunDir.xyz, 0.0)).xyz;
    if (sunView.z >= -0.05) {
        return vec3(0.0);
    }
    vec4 clip = Projection * vec4(sunView * 100.0, 1.0);
    vec2 sunUv = clip.xy / clip.w * 0.5 + 0.5;
    vec2 delta = (sunUv - uv) / 20.0;
    vec2 c = uv + delta * jitter;
    float acc = 0.0;
    float weight = 1.0;
    for (int i = 0; i < 20; i++) {
        c += delta;
        if (any(lessThan(c, vec2(0.0))) || any(greaterThan(c, vec2(1.0)))) {
            break;
        }
        if (isSky(texture(DepthSampler, c).r)) {
            acc += weight;
        }
        weight *= 0.93;
    }
    float toSun = length(sunUv - uv);
    float falloff = 1.0 - smoothstep(0.0, 1.6, toSun);
    float facing = smoothstep(-0.05, -0.5, sunView.z);
    return vec3(1.0, 0.86, 0.6) * (acc / 20.0) * falloff * facing * Fx2.x * Fx2.z * 0.55;
}

// Screen space reflection: marches the mirrored view ray through the depth buffer. Returns rgb and a hit weight in a.
vec4 reflectScene(vec3 viewPos, vec3 normal) {
    vec3 dir = normalize(reflect(normalize(viewPos), normal));
    vec3 p = viewPos + normal * 0.04;
    float step = 0.2;
    vec2 uv = texCoord;
    bool hit = false;
    for (int i = 0; i < 28; i++) {
        p += dir * step;
        step *= 1.16;
        if (!project(p, uv)) {
            break;
        }
        float d = texture(DepthSampler, uv).r;
        if (isSky(d)) {
            continue;
        }
        float sceneZ = viewFromDepth(uv, d).z;
        float gap = sceneZ - p.z;
        if (gap > 0.0 && gap < max(0.45, step * 1.6)) {
            hit = true;
            break;
        }
    }
    if (!hit) {
        // nothing on screen: mirror the sky above instead
        vec3 sky = texture(InSampler, vec2(texCoord.x, 0.96)).rgb;
        return vec4(sky, clamp(dir.y * 2.0, 0.0, 1.0) * 0.7);
    }
    vec2 edge = min(uv, 1.0 - uv);
    float fadeEdge = smoothstep(0.0, 0.12, min(edge.x, edge.y));
    float fadeRange = 1.0 - clamp(length(p - viewPos) / 40.0, 0.0, 1.0);
    return vec4(texture(InSampler, uv).rgb, fadeEdge * fadeRange);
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

    vec3 base = scene.rgb;
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    if (!sky) {
        vec3 p = viewFromDepth(texCoord, depth);
        vec3 world = viewToWorld(p) + CamAbs.xyz;
        float distance = length(p);
        if (Fx.x > 0.0 || Fx.y > 0.0 || Fx.z > 0.0) {
            vec3 n = normalize(cross(dFdx(p), dFdy(p)));
            if (dot(n, p) > 0.0) {
                n = -n;
            }
            float up = smoothstep(0.86, 0.97, (InvView * vec4(n, 0.0)).y);
            float facing = 1.0 - max(dot(n, normalize(-p)), 0.0);
            float puddle = Fx.z > 0.0 ? puddleMask(world.xz, Fx.z) * Fx.z : 0.0;
            float strength = Fx.x * (0.08 + 0.9 * pow(facing, 4.0)) + Fx.y * 0.4 * (0.35 + 0.65 * pow(facing, 2.0));
            strength = clamp(strength + puddle * (0.55 + 0.4 * pow(facing, 2.0)), 0.0, 0.92) * up;
            if (strength > 0.01) {
                vec4 mirrored = reflectScene(p, n);
                float dark = (0.3 * Fx.y + 0.25 * puddle) * up;
                base = mix(base * (1.0 - dark), mirrored.rgb, strength * mirrored.a);
            }
        }
        if (Fx.w > 0.0) {
            float low = exp(-max(world.y - 62.0, 0.0) * 0.035);
            float amount = (1.0 - exp(-distance * Fx.w * 0.014)) * (0.35 + 0.65 * low);
            vec3 tint = texture(InSampler, vec2(0.5, 0.97)).rgb;
            base = mix(base, tint, clamp(amount, 0.0, 0.7));
        }
    }
    base += sunShafts(texCoord, jitter);
    fragColor = vec4(base * ao + albedo * light + haze, 1.0);
}

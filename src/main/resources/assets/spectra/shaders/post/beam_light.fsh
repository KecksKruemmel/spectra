#version 330
#extension GL_ARB_separate_shader_objects : require

// Pass 1 of the beam light effect: works out how much light reaches every visible surface.
// Every spot where a beam ends lights the surfaces around it (with screen space shadow rays) and rays leaving
// each pixel gather light that other visible surfaces received. The result is irradiance without the surface
// colour, it is blurred and multiplied with the scene in the later passes.

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const float PI = 3.14159265;
const float STORE_SCALE = 0.25;

float noise(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

float spotEmission(int i, vec3 dirToLight) {
    vec3 n = SpotNormals[i].xyz;
    return dot(n, n) < 0.1 ? 1.0 : max(dot(n, -dirToLight), 0.0);
}

// Light that reaches a point from every spot, without any occlusion test.
vec3 spotLight(vec3 pos, vec3 normal, float maxRange) {
    vec3 sum = vec3(0.0);
    int count = int(Params.x);
    for (int i = 0; i < count; i++) {
        vec3 toLight = Spots[i].xyz - pos;
        float dist = length(toLight);
        if (dist > maxRange || dist < 0.01) {
            continue;
        }
        vec3 dir = toLight / dist;
        float lambert = max(dot(normal, dir), 0.0);
        float emit = spotEmission(i, dir);
        float falloff = 1.0 / (1.0 + 0.16 * dist * dist);
        sum += SpotColors[i].rgb * Spots[i].w * lambert * emit * falloff;
    }
    return sum;
}

// Walks from the surface towards a light in view space and checks the depth buffer on the way.
// Spots without a facing (lamps) sit inside a block, so the last stretch of the ray is not tested.
float visibility(vec3 fromView, vec3 toView, float jitter, float lightDistance, float margin) {
    int steps = int(Quality.y);
    for (int s = 1; s <= steps; s++) {
        float t = (float(s) - jitter) / float(steps + 1);
        if ((1.0 - t) * lightDistance < margin) {
            break;
        }
        vec3 p = mix(fromView, toView, t);
        vec2 uv;
        if (!project(p, uv)) {
            return 1.0;
        }
        float sceneDepth = texture(DepthSampler, uv).r;
        if (isSky(sceneDepth)) {
            continue;
        }
        float gap = (-p.z) - (-viewFromDepth(uv, sceneDepth).z);
        if (gap > 0.06 && gap < 0.8) {
            return 0.0;
        }
    }
    return 1.0;
}

vec3 directLight(vec3 pos, vec3 normal, vec3 viewPos, float jitter) {
    vec3 sum = vec3(0.0);
    int count = int(Params.x);
    float maxRange = Quality.z;
    vec3 origin = viewPos + (View * vec4(normal * 0.03, 0.0)).xyz;
    for (int i = 0; i < count; i++) {
        vec3 toLight = Spots[i].xyz - pos;
        float dist = length(toLight);
        if (dist > maxRange || dist < 0.01) {
            continue;
        }
        vec3 dir = toLight / dist;
        float lambert = max(dot(normal, dir), 0.0);
        float emit = spotEmission(i, dir);
        if (lambert * emit <= 0.0) {
            continue;
        }
        float falloff = 1.0 / (1.0 + 0.16 * dist * dist);
        float margin = dot(SpotNormals[i].xyz, SpotNormals[i].xyz) < 0.1 ? 0.95 : 0.0;
        float seen = visibility(origin, worldToView(Spots[i].xyz), jitter, dist, margin);
        sum += SpotColors[i].rgb * Spots[i].w * lambert * emit * falloff * seen;
    }
    return sum;
}

vec3 cosineDirection(vec3 normal, float u1, float u2) {
    float r = sqrt(u1);
    float phi = 2.0 * PI * u2;
    vec3 helper = abs(normal.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    vec3 tangent = normalize(cross(helper, normal));
    vec3 bitangent = cross(normal, tangent);
    return normalize(tangent * (r * cos(phi)) + bitangent * (r * sin(phi)) + normal * sqrt(max(0.0, 1.0 - u1)));
}

// Light that other visible surfaces pass on to this pixel.
vec3 bounceLight(vec3 pos, vec3 normal, vec3 viewPos, vec2 pixel) {
    int rays = int(Params.y);
    int steps = int(Quality.x);
    float range = Quality.z * 0.5;
    vec3 sum = vec3(0.0);
    vec3 start = viewPos + (View * vec4(normal * 0.04, 0.0)).xyz;
    for (int r = 0; r < rays; r++) {
        float u1 = fract(noise(pixel + float(r) * 17.31) + float(r) / float(rays));
        float u2 = noise(pixel.yx * 1.37 + float(r) * 5.77);
        vec3 dir = cosineDirection(normal, u1, u2);
        vec3 viewDir = (View * vec4(dir, 0.0)).xyz;
        for (int s = 1; s <= steps; s++) {
            float t = range * (float(s) - noise(pixel + float(s))) / float(steps);
            vec3 p = start + viewDir * t;
            vec2 uv;
            if (!project(p, uv)) {
                break;
            }
            float sceneDepth = texture(DepthSampler, uv).r;
            if (isSky(sceneDepth)) {
                continue;
            }
            vec3 hitView = viewFromDepth(uv, sceneDepth);
            float gap = (-p.z) - (-hitView.z);
            if (gap > 0.0 && gap < 0.5) {
                vec3 hitAlbedo = clamp(texture(InSampler, uv).rgb * 2.0, 0.05, 1.0);
                sum += hitAlbedo * spotLight(viewToWorld(hitView), -dir, Quality.z) * (1.0 - t / (range + 0.001));
                break;
            }
        }
    }
    return sum / float(max(rays, 1));
}

// Indirect light for the whole scene: rays leaving the surface pick up the colour of whatever visible surface they hit.
// Sunlit grass tints the shade under a tree, a lava pool lights the cave around it, and so on.
vec3 globalBounce(vec3 normal, vec3 viewPos, vec2 pixel) {
    int rays = int(Gi.x);
    int steps = int(Gi.w);
    float range = Gi.z;
    vec3 sum = vec3(0.0);
    vec3 start = viewPos + (View * vec4(normal * 0.05, 0.0)).xyz;
    for (int r = 0; r < rays; r++) {
        float u1 = fract(noise(pixel * 0.97 + float(r) * 11.13) + float(r) / float(rays));
        float u2 = noise(pixel.yx * 1.71 + float(r) * 3.91);
        vec3 viewDir = (View * vec4(cosineDirection(normal, u1, u2), 0.0)).xyz;
        for (int s = 1; s <= steps; s++) {
            float t = range * (float(s) - noise(pixel + float(s) * 3.0)) / float(steps);
            vec3 p = start + viewDir * t;
            vec2 uv;
            if (!project(p, uv)) {
                break;
            }
            float sceneDepth = texture(DepthSampler, uv).r;
            if (isSky(sceneDepth)) {
                continue;
            }
            float gap = (-p.z) - (-viewFromDepth(uv, sceneDepth).z);
            if (gap > 0.0 && gap < 0.6) {
                sum += texture(InSampler, uv).rgb * (1.0 - t / range);
                break;
            }
        }
    }
    return sum / float(max(rays, 1));
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    float mode = Quality.w;
    vec3 viewPos = viewFromDepth(texCoord, depth);
    vec3 worldPos = viewToWorld(viewPos);

    if (mode >= 2.5) {
        fragColor = vec4(fract(worldPos), 1.0);
        return;
    }
    if (isSky(depth)) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }

    vec3 normal = normalize(cross(dFdx(worldPos), dFdy(worldPos)));
    if (dot(normal, worldPos) > 0.0) {
        normal = -normal;
    }
    vec2 pixel = gl_FragCoord.xy;
    vec3 light = directLight(worldPos, normal, viewPos, noise(pixel));
    if (Params.y > 0.5) {
        light += bounceLight(worldPos, normal, viewPos, pixel) * 0.9;
    }
    vec3 indirect = Gi.x > 0.5 ? globalBounce(normal, viewPos, pixel) * Gi.y : vec3(0.0);
    fragColor = vec4(min((light * Params.w + indirect) * STORE_SCALE, vec3(1.0)), 1.0);
}

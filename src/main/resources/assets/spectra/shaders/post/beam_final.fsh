#version 330
#extension GL_ARB_separate_shader_objects : require

// Last pass: adds the bloom, then the image look (sharpen, exposure, tone mapping, saturation, contrast, warmth, vignette, grain).

#include <spectra:beam_common.glsl>

uniform sampler2D InSampler;
uniform sampler2D BloomSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// S curve: deepens the shadows and lifts the highlights, leaves black and white where they are
vec3 scurve(vec3 x) {
    x = clamp(x, 0.0, 1.0);
    return x * x * (3.0 - 2.0 * x);
}

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;

    float sharpen = Look2.x;
    if (sharpen > 0.0) {
        vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
        vec3 around = texture(InSampler, texCoord + vec2(px.x, 0.0)).rgb
                + texture(InSampler, texCoord - vec2(px.x, 0.0)).rgb
                + texture(InSampler, texCoord + vec2(0.0, px.y)).rgb
                + texture(InSampler, texCoord - vec2(0.0, px.y)).rgb;
        color += clamp(color - around * 0.25, -0.12, 0.12) * sharpen * 1.5;
    }

    color += texture(BloomSampler, texCoord).rgb * Misc.z * 1.4;
    color *= Look.x;
    color *= vec3(1.0 + Look.w * 0.07, 1.0 + Look.w * 0.01, 1.0 - Look.w * 0.09);

    // soft shoulder so strong light rolls off instead of clipping, optionally followed by an S curve
    vec3 shoulder = color / (1.0 + max(color - 0.8, 0.0) * 0.55);
    color = mix(shoulder, scurve(shoulder), Look2.y);

    float grade = Misc.w;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(vec3(luma), color, Look.y * (1.0 + 0.18 * grade));
    color = (color - 0.5) * (Look.z * (1.0 + 0.08 * grade)) + 0.5;

    vec2 centered = texCoord - 0.5;
    color *= 1.0 - Look2.z * 0.9 * dot(centered, centered);

    color += (hash(texCoord * vec2(textureSize(InSampler, 0))) - 0.5) * Look2.w;
    fragColor = vec4(max(color, 0.0), 1.0);
}

#ifndef SPECTRA_BEAM_COMMON_GLSL
#define SPECTRA_BEAM_COMMON_GLSL

// Shared by all passes of the beam light effect. The block is filled by the mod every frame.
layout(std140) uniform BeamConfig {
    mat4 Projection;
    mat4 InvProjection;
    mat4 View;
    mat4 InvView;
    vec4 Params;      // x spot count, y bounce rays, z segment count, w gain
    vec4 Quality;     // x bounce steps, y shadow steps, z range, w debug view
    vec4 Spots[16];       // xyz position relative to the camera, w intensity
    vec4 SpotNormals[16]; // xyz direction the spot faces
    vec4 SpotColors[16];
    vec4 SegA[24];        // xyz start, w intensity
    vec4 SegB[24];        // xyz end
    vec4 SegColors[24];
    vec4 Gi;          // x rays, y strength, z range in blocks, w steps
    vec4 Misc;        // x 1 when the depth buffer is reversed with a zero to one range, y occlusion, z bloom, w grade
    mat4 PrevViewProj;  // previous frame: projection * view rotation
    vec4 CamDelta;      // xyz camera movement since the previous frame, w 1 when history must be dropped
    vec4 Look;        // x exposure, y saturation, z contrast, w warmth
    vec4 Look2;       // x sharpen, y tone mapping, z vignette, w film grain
    vec4 Fx;          // x reflections, y wetness, z puddles (both already scaled by the rain), w fog
    vec4 Fx2;         // x sun shafts, y unused, z daylight 0..1, w unused
    vec4 SunDir;      // xyz world direction towards the sun
    vec4 CamAbs;      // xyz camera position in the world, x and z wrapped to 4096
};

bool isSky(float depth) {
    return Misc.x > 0.5 ? depth <= 0.0 : depth >= 1.0;
}

vec3 viewFromDepth(vec2 uv, float depth) {
    float ndcZ = Misc.x > 0.5 ? max(depth, 1.0e-6) : min(depth, 0.999999) * 2.0 - 1.0;
    vec4 clip = vec4(uv * 2.0 - 1.0, ndcZ, 1.0);
    vec4 view = InvProjection * clip;
    return view.xyz / view.w;
}

vec3 viewToWorld(vec3 v) {
    return (InvView * vec4(v, 1.0)).xyz;
}

vec3 worldToView(vec3 w) {
    return (View * vec4(w, 1.0)).xyz;
}

bool project(vec3 view, out vec2 uv) {
    vec4 clip = Projection * vec4(view, 1.0);
    if (clip.w <= 0.001) {
        return false;
    }
    uv = clip.xy / clip.w * 0.5 + 0.5;
    return all(greaterThan(uv, vec2(0.0))) && all(lessThan(uv, vec2(1.0)));
}

#endif

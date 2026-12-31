#version 150

// TintPass defines MAX_LIGHTS, ACROSS and SLOT
const vec3 ATLAS = vec3(ACROSS * SLOT, ACROSS * SLOT, SLOT);
// the atlas holds sixteenths of a light level in one byte
const float LEVELS = 255.0 / 16.0;

uniform sampler2D Depth;
uniform sampler3D Fields;
uniform mat4 InverseViewProjection;
uniform int Count;
uniform vec4 Lights[MAX_LIGHTS];
uniform vec4 Spreads[MAX_LIGHTS];
uniform vec4 Corners[MAX_LIGHTS];
uniform vec4 Tints[MAX_LIGHTS];
uniform float Flickers[MAX_LIGHTS];

// this pixel's line of sight, before the depth is added
in vec4 ray;

out vec4 fragColor;

// relative to the camera
vec3 positionAt(vec4 ray, float depth) {
    vec4 position = ray + InverseViewProjection[2] * (depth * 2.0 - 1.0);
    return position.xyz / position.w;
}

// the step to the nearer neighbour, so the edge of a block keeps the normal of its own face
vec3 edge(ivec2 pixel, ivec2 offset, vec4 across, vec3 position) {
    bool first = any(lessThan(pixel - offset, ivec2(0)));
    bool last = any(greaterThanEqual(pixel + offset, textureSize(Depth, 0)));
    vec3 ahead = last ? vec3(0.0) : positionAt(ray + across, texelFetch(Depth, pixel + offset, 0).r) - position;
    vec3 behind = first ? vec3(0.0) : position - positionAt(ray - across, texelFetch(Depth, pixel - offset, 0).r);
    if (first || last) {
        return first ? ahead : behind;
    }
    return dot(ahead, ahead) < dot(behind, behind) ? ahead : behind;
}

float falloff(float distance, float radius) {
    float t = clamp(distance / radius, 0.0, 1.0);
    return 1.0 - t * t * (3.0 - 2.0 * t);
}

// what the light spread to this point, with the closed cells left out of the blend
float spread(int light, vec3 point) {
    float side = 2.0 * ceil(Lights[light].w) + 1.0;
    vec3 local = point - Corners[light].xyz;
    if (any(lessThan(local, vec3(0.0))) || any(greaterThan(local, vec3(side)))) {
        return 0.0;
    }
    local = clamp(local, vec3(0.5), vec3(side - 0.5));
    float slot = Corners[light].w;
    vec2 origin = vec2(mod(slot, ACROSS), floor(slot / ACROSS)) * SLOT;
    vec2 cell = texture(Fields, vec3(origin + local.xz, local.y) / ATLAS).rg;
    return cell.g < 0.01 ? 0.0 : cell.r / cell.g * LEVELS;
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float depth = texelFetch(Depth, pixel, 0).r;
    if (depth >= 1.0) {
        discard;
    }
    vec3 position = positionAt(ray, depth);
    bool near = false;
    for (int i = 0; i < Count && !near; i++) {
        vec3 apart = position - Lights[i].xyz;
        float reach = Lights[i].w + 1.0;
        near = dot(apart, apart) < reach * reach;
    }
    if (!near) {
        discard;
    }

    vec2 texel = 2.0 / vec2(textureSize(Depth, 0));
    vec3 right = edge(pixel, ivec2(1, 0), InverseViewProjection[0] * texel.x, position);
    vec3 up = edge(pixel, ivec2(0, 1), InverseViewProjection[1] * texel.y, position);
    vec3 normal = normalize(cross(right, up));
    if (dot(normal, position) > 0.0) {
        normal = -normal;
    }
    vec3 point = position + normal * 0.5;

    float total = 0.0;
    float ambient = 0.0;
    vec4 change = vec4(0.0);
    for (int i = 0; i < Count; i++) {
        vec4 light = Lights[i];
        vec3 apart = point - light.xyz;
        if (dot(apart, apart) >= light.w * light.w) {
            continue;
        }
        vec4 spreadFrom = Spreads[i];
        float now = falloff(length(apart), light.w) * spreadFrom.w;
        if (now < 0.05) {
            continue;
        }
        float open = falloff(distance(point, spreadFrom.xyz), light.w) * spreadFrom.w;
        float own = now * clamp(spread(i, point) * 1.1 / max(open, 0.5), 0.0, 1.0);
        total += own;
        ambient += own * Tints[i].w;
        change += own * vec4(Tints[i].rgb - 1.0, Flickers[i]);
    }
    if (total < 0.05) {
        discard;
    }

    change /= total + ambient / total;
    // drawn with DST_COLOR, SRC_COLOR, which doubles it
    fragColor = vec4(clamp((1.0 + change.rgb) * (1.0 + change.a), 0.0, 2.0) * 0.5, 1.0);
}

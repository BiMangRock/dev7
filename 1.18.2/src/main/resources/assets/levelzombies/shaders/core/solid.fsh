#version 150

// 어떤 크기의 상자든 한 칸에 16픽셀인 블록 그림을 입히고, 모서리 결과 구석 그늘을 그린다.
// 구덩이 안은 땅에 난 구멍으로 들여다보이는 부분만 그리고, 깊이는 구멍이 난 땅의 것으로 적는다.

uniform mat4 ProjMat;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
// 모양(0 없음, 1 동그라미, 2 갈라진 틈, 3 네모), 크기, 길이, 벌어진 정도
uniform vec4 PitShape;
uniform vec3 PitCenter;
uniform vec3 PitRight;
uniform vec3 PitUp;
uniform vec3 PitBack;

in vec4 color;
in vec2 spot;
in vec2 edge;
in float height;
in vec3 eye;
flat in int look;

out vec4 fragColor;

float hash(vec2 p, float seed) {
    p = fract(p * vec2(0.1031, 0.1130) + seed * 0.37);
    p += dot(p, p.yx + 33.33);
    return fract((p.x + p.y) * p.y * 17.0);
}

bool isOpen(vec2 p) {
    if (PitShape.x < 1.5) return dot(p, p) < PitShape.y * PitShape.y;
    if (PitShape.x < 2.5) {
        float middle = 0.9 * sin(p.x * 1.25) + 0.45 * sin(p.x * 2.9), side = p.x / PitShape.y;
        return abs(p.y - middle) < 1.5 * (1.0 - side * side) * PitShape.w;
    }
    return abs(p.x) < PitShape.y && abs(p.y) < PitShape.z;
}

void main() {
    gl_FragDepth = gl_FragCoord.z;
    if (PitShape.x > 0.5) {
        float down = dot(eye, PitUp), far = dot(PitCenter, PitUp);
        if (far >= -0.05 || down >= far + 0.002) discard;
        vec3 hit = eye * (far / down), gap = hit - PitCenter;
        if (!isOpen(vec2(dot(gap, PitRight), dot(gap, PitBack)))) discard;
        vec4 clip = ProjMat * vec4(hit, 1.0);
        // 구덩이 안의 앞뒤는 아주 작은 차이로만 남긴다.
        gl_FragDepth = 0.5 * clip.z / clip.w + 0.5 - 0.00002 - 0.00004 * (1.0 - clamp((length(eye) - length(hit)) / 8.0, 0.0, 1.0));
    }
    int kind = look & 3, face = look >> 2;
    float seed = fract(dot(color.rgb, vec3(7.13, 3.71, 5.37)));
    vec2 pixel = spot * 16.0, cell = floor(pixel + 0.001), inside = edge - abs(spot);
    float wide = max(fwidth(pixel.x), fwidth(pixel.y)), sharp = clamp(1.6 - wide, 0.0, 1.0);
    float least = min(edge.x, edge.y), line = min(0.0625, least * 0.34), shift = float(face) * 9.0;
    float grain = hash(cell + shift, seed), patch_ = hash(floor(pixel / 4.0) + shift * 3.0, seed);
    float tone = kind == 0 ? 0.8 + 0.11 * floor(grain * 3.0) + 0.16 * (patch_ - 0.5) : kind == 1 ? 0.92 + 0.05 * floor(grain * 4.0) : 0.93 + 0.045 * floor(grain * 4.0);
    if (kind == 0) tone *= 1.0 - 0.22 * step(0.9, hash(floor(pixel / vec2(5.0, 2.0)) + 71.0 + shift, seed));
    float top = step(inside.y, line) * step(0.0, spot.y), bottom = step(inside.y, line) * step(spot.y, 0.0), side = step(inside.x, line);
    float rim = face == 0 ? 1.0 + 0.13 * max(max(top, bottom), side) : 1.0 + 0.2 * top - 0.24 * bottom - 0.1 * side * (1.0 - top);
    vec3 paint = color.rgb;
    if (kind == 2) {
        float middle = clamp(min(inside.x, inside.y) / max(least, 0.001), 0.0, 1.0);
        paint += (vec3(1.0) - paint) * 0.16 * middle * step(0.5, max(max(paint.r, paint.g), paint.b));
    }
    paint *= mix(1.0, tone * rim, sharp * (kind == 2 ? 0.5 : 1.0));
    float deep = mix(0.42, 1.0, smoothstep(-3.4, -0.1, height));
    float foot = face == 0 || height < -0.25 ? 1.0 : 0.62 + 0.38 * smoothstep(-0.05, 0.55, height);
    paint *= deep * (kind == 2 ? mix(1.0, foot, 0.5) : foot);
    float fog = smoothstep(FogStart, FogEnd, length(eye));
    fragColor = vec4(mix(paint, FogColor.rgb, fog * FogColor.a), color.a);
}

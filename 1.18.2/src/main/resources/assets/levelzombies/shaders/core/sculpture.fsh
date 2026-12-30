#version 150

// 도안 모델과, 물이나 피처럼 출렁이는 겉면을 그린다.
// 구덩이 안은 땅에 난 둥근 구멍으로 들여다보이는 부분만 그리고, 깊이는 구멍이 난 땅의 것으로 적는다. solid.fsh와 같은 방식이다.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform mat4 ProjMat;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
// 거품의 색. 네 번째가 1이면 출렁이는 겉면이다.
uniform vec4 Foam;
// 구멍의 반지름. 0이면 구덩이가 아니다.
uniform float PitWide;
uniform vec3 PitCenter;
uniform vec3 PitUp;

in vec4 color;
in vec2 spot;
in vec3 eye;

out vec4 fragColor;

void main() {
    gl_FragDepth = gl_FragCoord.z;
    if (PitWide > 0.0) {
        float down = dot(eye, PitUp), far = dot(PitCenter, PitUp);
        if (far >= -0.05 || down >= far + 0.002) discard;
        vec3 hit = eye * (far / down), gap = hit - PitCenter;
        if (dot(gap, gap) > PitWide * PitWide) discard;
        vec4 clip = ProjMat * vec4(hit, 1.0);
        gl_FragDepth = 0.5 * clip.z / clip.w + 0.5 - 0.00002 - 0.00004 * (1.0 - clamp((length(eye) - length(hit)) / 8.0, 0.0, 1.0));
    }
    vec4 paint = texture(Sampler0, spot);
    vec3 shown;
    if (Foam.a > 0.5) {
        float foam = step(1.02 - color.a, texture(Sampler0, spot * vec2(2.0, 1.0) + vec2(0.37, 0.11)).a);
        shown = mix(paint.rgb * color.g * 1.3 * (color.r + 0.42), Foam.rgb * (0.8 * color.r + 0.45), foam);
    } else {
        if (paint.a < 0.5) discard;
        vec4 glow = texture(Sampler1, spot);
        shown = paint.rgb * color.rgb + glow.rgb * glow.a * color.a;
    }
    float fog = smoothstep(FogStart, FogEnd, length(eye));
    fragColor = vec4(mix(shown, FogColor.rgb, fog * FogColor.a), 1.0);
}

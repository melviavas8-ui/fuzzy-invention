#version 330
#extension GL_ARB_separate_shader_objects : require

// Пульсирующий контур для esp.glow: ореол снаружи силуэта с бегущими от тела волнами
// и лёгкая заливка самого тела. Все сэмплеры читаются по texCoord0:
//   Sampler0.r — покрытие силуэта, размытое на radius пикселей;
//   Sampler1   — резкий силуэт (.rgb — цвета модели, .a — покрытие);
//   Sampler2   — текущий кадр (объяви его — и клиент будет копировать кадр для тебя).
// Выход premultiplied: vec4(rgb, 0.0) — свечение поверх кадра, vec4(rgb * a, a) — наложение.
// uP0 — скорость волн, uP1 — сила заливки тела; uSize — радиус.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(std140) uniform SadnesScriptFx {
    float uTime;
    float uSize;
    float uP0;
    float uP1;
    float uP2;
    float uP3;
    float uPad0;
    float uPad1;
};

layout(location = 3) in vec2 texCoord0;
layout(location = 0) in vec4 tint;

layout(location = 0) out vec4 fragColor;

void main() {
    float blurred = texture(Sampler0, texCoord0).r;
    float sharp = texture(Sampler1, texCoord0).a;
    float halo = clamp(blurred - sharp, 0.0, 1.0);
    if (halo <= 0.002 && sharp <= 0.002) discard;

    float wave = 0.5 + 0.5 * sin(halo * 18.0 - uTime * max(uP0, 0.1) * 6.0);
    vec3 glow = tint.rgb * halo * (0.6 + wave * 0.9) * tint.a;
    float fill = sharp * clamp(uP1, 0.0, 1.0) * tint.a;
    fragColor = vec4(glow + tint.rgb * fill, fill);
}

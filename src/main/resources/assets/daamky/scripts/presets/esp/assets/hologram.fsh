#version 330
#extension GL_ARB_separate_shader_objects : require

// Голограмма для esp.chams: полупрозрачное тело, бегущие строки развёртки и яркая кромка.
// Входы — как у встроенного чамса: vertexColor (color из скрипта), texCoord0 (скин в Sampler0),
// viewPos/viewNormal (вид), localPos (от ног сущности — узор едет вместе с ней).
// Выход premultiplied: vec4(rgb * a, a) — наложение, vec4(rgb, 0.0) — чистое свечение.
// uP0 — плотность строк на блок, uP1 — скорость бега.
// Комментарии внутри uniform-блока не пиши: их не переваривает конвертер VulkanMod.

uniform sampler2D Sampler0;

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

layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 texCoord0;
layout(location = 0) in vec3 viewPos;
layout(location = 1) in vec3 viewNormal;
layout(location = 4) in vec3 localPos;

layout(location = 0) out vec4 fragColor;

void main() {
    if (texture(Sampler0, texCoord0).a < 0.1) discard;

    vec3 n = normalize(viewNormal);
    vec3 v = normalize(-viewPos);
    float rim = pow(1.0 - clamp(abs(dot(n, v)), 0.0, 1.0), 2.0);
    float lines = 0.5 + 0.5 * sin((localPos.y * max(uP0, 1.0) - uTime * uP1) * 6.2831853);

    float alpha = clamp(0.15 + lines * 0.25 + rim * 0.85, 0.0, 1.0) * vertexColor.a;
    vec3 color = vertexColor.rgb * (0.55 + lines * 0.45) + vec3(rim * 0.35);
    fragColor = vec4(color * alpha, alpha);
}

#version 330
#extension GL_ARB_separate_shader_objects : require

// Шаблон шейдера скрипта: мягкое пульсирующее свечение. Квад собран лицом к камере,
// бленд аддитивный без записи глубины — цвет отдаём премультиплаем: vec4(rgb * a, a).
//
// Интерфейс фиксированный: uv 0..1 внутри квада, vertexColor — цвет из скрипта,
// UBO SadnesScriptFx — время и четыре свободных параметра из fx.draw(..., p0..p3); здесь uP0 —
// скорость пульса. Комментарии внутри uniform-блока не пиши: их не переваривает конвертер VulkanMod.

layout(location = 0) in vec2 uv;
layout(location = 2) in vec4 vertexColor;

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

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 centered = uv * 2.0 - 1.0;
    float dist = length(centered);
    if (dist > 1.0) discard;

    float pulse = 0.85 + 0.15 * sin(uTime * max(uP0, 0.05) * 3.0);
    float glow = exp(-dist * dist * 10.0 / pulse) + exp(-dist * 3.0) * 0.35;

    float alpha = clamp(glow, 0.0, 1.0) * vertexColor.a;
    if (alpha <= 0.004) discard;
    fragColor = vec4(vertexColor.rgb * alpha, alpha);
}

#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 2) in vec4 vertexColor;
layout(location = 3) in float edgePx;
layout(location = 4) in float halfPx;

layout(location = 0) out vec4 fragColor;

// Поток ветра: вершинник общий с AA-линиями (core/world/line) и отдаёт пиксельное расстояние до оси ленты.
// Вместо плотной линии с резким краем — гауссов профиль по всей ширине: полоса выглядит размытой струёй воздуха.
void main() {
    fragColor = vec4(0.0);
    float d = abs(edgePx) / max(halfPx, 0.001);
    float a = vertexColor.a * exp(-3.0 * d * d);
    if (a <= 0.002) discard;
    fragColor = vec4(vertexColor.rgb, a);
}

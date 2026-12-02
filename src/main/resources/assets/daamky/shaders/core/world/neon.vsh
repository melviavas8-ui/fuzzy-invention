#version 330
#extension GL_ARB_separate_shader_objects : require

// Неоновая трубка глифа «Бесконечность». Лента строится на CPU в плоскости, обращённой к камере,
// поэтому вершиннику остаётся только протащить сечение во фрагмент: UV0.x — знаковая координата
// поперёк ленты (0 на оси, ±1 на геометрической кромке), UV0.y — накал ядра (1 — трубка с добела
// раскалённой нитью, 0 — только цвет, для прохода в offscreen-bloom).
// UBO-блоки объявлены вручную, как в остальных шейдерах проекта (см. core/particle/fluff.vsh).

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 2) out vec4 vertexColor;
layout(location = 0) out vec2 tube;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color * ColorModulator;
    tube = UV0;
}

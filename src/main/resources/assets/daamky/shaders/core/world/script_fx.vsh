#version 330
#extension GL_ARB_separate_shader_objects : require

// Вершинник для шейдеров скриптов: квад уже собран на CPU лицом к камере, здесь остаётся
// перевести его в клип-пространство и протащить координату внутри квада (uv 0..1) и цвет.
// UBO-блоки объявлены вручную, как в остальных шейдерах проекта (см. core/world/neon.vsh).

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

layout(location = 0) out vec2 uv;
layout(location = 2) out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    vertexColor = Color * ColorModulator;
}

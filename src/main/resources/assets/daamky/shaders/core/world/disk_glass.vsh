#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) in vec3 Position;   // позиция диска относительно камеры
layout(location = 1) in vec2 UV0;        // x = фаза времени, y = сила искажения
layout(location = 2) in vec4 Color;      // оттенок «стекла» (a = сила окраски)

layout(location = 1) out vec2 params;
layout(location = 0) out vec4 tint;
layout(location = 2) out vec2 flatPos;   // горизонтальные координаты для процедурного шума ряби

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    params = UV0;
    tint = Color;
    flatPos = Position.xz;
}

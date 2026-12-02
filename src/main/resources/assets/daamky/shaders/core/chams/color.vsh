#version 330
#extension GL_ARB_separate_shader_objects : require

// 3D-чамс: рендер самой геометрии модели (entity-формат), а не экранного силуэта.
// Вершины приходят уже в view-space (MatrixStack мира запекает поворот камеры),
// поэтому viewPos/viewNormal дают честный френель. TextureMat сюда кладётся НЕ
// текстурной матрицей, а ЯКОРЕМ КОНКРЕТНОЙ СУЩНОСТИ (view -> локальные координаты
// относительно её ног): узор приклеен к мобу, едет вместе с ним, у каждого свой,
// и не дрожит от float-точности на больших мировых координатах.
// invariant: chams/outline.vsh считает позицию тем же выражением и полагается на
// побитовое совпадение глубины (EQUAL против prepass) — не убирать.

invariant gl_Position;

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
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec3 Normal;

layout(location = 2) out vec4 vertexColor;
layout(location = 3) out vec2 texCoord0;
layout(location = 0) out vec3 viewPos;
layout(location = 1) out vec3 viewNormal;
layout(location = 4) out vec3 localPos;

void main() {
    vec4 pos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * pos;
    viewPos = pos.xyz;
    viewNormal = mat3(ModelViewMat) * Normal;
    localPos = (TextureMat * vec4(Position, 1.0)).xyz;
    vertexColor = Color * ColorModulator;
    texCoord0 = UV0;
}

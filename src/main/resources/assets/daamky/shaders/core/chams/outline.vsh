#version 330
#extension GL_ARB_separate_shader_objects : require

// Кайма Outline-чамса: ТА ЖЕ геометрия, что у цветового прохода — позиция считается
// идентично color.vsh и объявлена invariant, поэтому depth-тест EQUAL против
// prepass-глубины сходится бит-в-бит. В атрибуте света (UV2, чамсам освещение не
// нужно) лежат «углы квада» (0,0)/(1,0)/(1,1)/(0,1) по порядку обхода (см.
// ModelChamsRenderer.buildOutlineVbo): их интерполяция даёт fsh позицию внутри
// грани — по ней рисуются линии по кромке КАЖДОЙ грани части модели.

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
layout(location = 3) in ivec2 UV2;

layout(location = 2) out vec4 vertexColor;
layout(location = 3) out vec2 texCoord0;
layout(location = 0) out vec2 cornerUv;

void main() {
    vec4 pos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * pos;
    vertexColor = Color * ColorModulator;
    texCoord0 = UV0;
    cornerUv = vec2(UV2);
}

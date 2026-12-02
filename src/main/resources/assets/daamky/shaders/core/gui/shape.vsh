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

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;
layout(location = 6) in float LineWidth;

layout(location = 2) out vec4 vertexColor;
layout(location = 0) out vec2 quadCoord;
layout(location = 1) out vec4 radiusData;
layout(location = 6) out vec2 smoothnessData;
layout(location = 5) out float valueData;
layout(location = 4) out float typeData;
layout(location = 3) out vec2 screenUv;

const float RADIUS_SCALE = 16.0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // UV экрана для blur-ветки: не зависит от размера blur-текстуры (она может быть
    // даунскейлена). Ortho-проекция (w=1) — интерполяция по квадрату точная.
    screenUv = gl_Position.xy * 0.5 + 0.5;
    vertexColor = Color;
    quadCoord = UV0;
    radiusData = vec4(UV1.xy, UV2.xy) / RADIUS_SCALE;
    smoothnessData = Normal.yz;
    valueData = LineWidth;
    typeData = Normal.x;
}

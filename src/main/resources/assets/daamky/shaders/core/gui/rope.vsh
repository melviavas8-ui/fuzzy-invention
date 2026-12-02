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
layout(location = 5) in float LineWidth;

layout(location = 2) out vec4 vertexColor;
layout(location = 0) out vec2 quadCoord;
layout(location = 3) out float bodyThick;    // px (device)
layout(location = 5) out float spineThick;   // px (device)
layout(location = 4) out float glowRadius;   // px (device)
layout(location = 6) out float knotRadius;   // px (device)
layout(location = 1) out float phase;        // 0..1 — пульс/анимация

const float SCALE16 = 16.0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    quadCoord = UV0;
    bodyThick = LineWidth;
    spineThick = float(UV1.x) / SCALE16;
    glowRadius = float(UV1.y) / SCALE16;
    knotRadius = float(UV2.x) / SCALE16;
    phase = float(UV2.y) / 1000.0;   // 0..1, целочисленный канал (без квантизации NORMAL-байта)
}

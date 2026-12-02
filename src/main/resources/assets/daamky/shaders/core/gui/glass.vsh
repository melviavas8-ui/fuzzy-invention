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
layout(location = 1) in vec4 Color;      // rgb = цвет-примесь стекла (tint), a = альфа панели (fade)
layout(location = 2) in vec2 UV0;        // локальная координата квада 0..1
layout(location = 3) in ivec2 UV1;       // x = радиус угла (знак = squircle), y = доля примеси tint * PARAM_SCALE
layout(location = 4) in ivec2 UV2;       // x = суммарная сила тени * PARAM_SCALE
layout(location = 5) in vec3 Normal;     // rgb цвета тени (нормализован в [0,1])
layout(location = 6) in float LineWidth; // spread тени в пикселях устройства

layout(location = 2) out vec4 tintColor;
layout(location = 0) out vec2 quadCoord;
layout(location = 1) out float radiusData;
layout(location = 4) out float tintAmount;
layout(location = 5) out vec3 shadowColor;
layout(location = 6) out float shadowStrength;
layout(location = 7) out float spreadPx;
layout(location = 3) out vec2 screenUv;

const float RADIUS_SCALE = 16.0;
const float PARAM_SCALE = 8192.0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // UV экрана для сэмплинга размытого фона: даунскейл blur-текстуры не важен (ortho, w=1).
    screenUv = gl_Position.xy * 0.5 + 0.5;
    tintColor = Color;
    quadCoord = UV0;
    radiusData = float(UV1.x) / RADIUS_SCALE;
    tintAmount = float(UV1.y) / PARAM_SCALE;
    shadowStrength = float(UV2.x) / PARAM_SCALE;
    shadowColor = Normal;
    spreadPx = LineWidth;
}

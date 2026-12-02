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
layout(location = 1) out vec2 arrowAngles;   // (азимут стрелки, подъём камеры) в радианах
layout(location = 3) out vec2 arrowShine;    // (фаза бегущего блика 0..1, его сила 0..1)

const float ANGLE_SCALE = 16.0;   // градусы упакованы ×16
const float UNIT_SCALE = 10000.0; // доли упакованы ×10000
const float DEG_TO_RAD = 0.017453292;

vec3 srgbToLinear(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = vec4(srgbToLinear(Color.rgb), Color.a);
    quadCoord = UV0;
    arrowAngles = vec2(UV1) / ANGLE_SCALE * DEG_TO_RAD;
    arrowShine = vec2(UV2) / UNIT_SCALE;
}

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
layout(location = 3) out vec3 slimeParams;  // x — ховер 0..1, y — курсор по ширине 0..1, z — режим
layout(location = 4) out vec3 slimeSplash;  // x — возраст всплеска 0..1, y — его место по ширине, z — наклон -1..1
layout(location = 5) out float slimeTime;   // секунды (со сдвигом фазы конкретной кнопки)

const float RADIUS_SCALE = 16.0;
const float PACK = 10000.0;

vec3 srgbToLinear(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = vec4(srgbToLinear(Color.rgb), Color.a);
    quadCoord = UV0;
    // Скругление у всех фигур этого шейдера однородное (кнопки, капсулы, панели), поэтому под
    // радиус хватает ОДНОГО канала, а три освободившихся ушли под всплеск и наклон поверхности.
    radiusData = vec4(float(UV1.x)) / RADIUS_SCALE;
    slimeParams = Normal;
    slimeSplash = vec3(float(UV1.y) / PACK, float(UV2.x) / PACK, float(UV2.y) / (PACK * 0.5) - 1.0);
    slimeTime = LineWidth;
}

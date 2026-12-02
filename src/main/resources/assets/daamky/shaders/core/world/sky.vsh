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
layout(std140) uniform SadnesSky {
    float Time;
    int Variant;
    float Brightness;
    float Opacity;
    int Quality;
    float SkyR;
    float SkyG;
    float SkyB;
    mat4 PrevViewProj;
    float ScaleX;
    float ScaleY;
    float OffsetX;
    float OffsetY;
    int JitterX;
    int JitterY;
    float OriginTop;
    float HistoryValid;
    float PixelScale;
    float SkyPad0;
    float SkyPad1;
    float SkyPad2;
};

layout(location = 0) in vec3 Position;

layout(location = 0) out vec3 skyDir;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    gl_Position.xy = gl_Position.xy * vec2(ScaleX, ScaleY) + vec2(OffsetX, OffsetY) * gl_Position.w;
    // Небо рисуется ПОСЛЕ непрозрачного мира (шов перед translucent, SectionRenderStateMixin):
    // z=w прижимает куб к дальней плоскости, и LEQUAL-тест пропускает фрагмент только там,
    // где глубина осталась 1.0 — процедурка считается лишь на реально видимых пикселях неба.
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    gl_Position.z = 0.0;
    #else
    gl_Position.z = -gl_Position.w;
    #endif
    skyDir = Position;
}

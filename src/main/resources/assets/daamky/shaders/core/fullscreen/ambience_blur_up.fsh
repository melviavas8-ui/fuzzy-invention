#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 3) in vec2 texCoord0;
layout(location = 0) flat in float blurOffset;

layout(location = 0) out vec4 fragColor;

// Dual-Kawase UP c сохранением альфы (в отличие от общего blur_up): tent-фильтр 8 тапов.
// Тот же шейдер работает и аддитивным подъёмом блума — режим решает бленд pipeline.
void main() {
    vec2 halfpixel = 0.5 / vec2(textureSize(Sampler0, 0));

    vec4 sum = texture(Sampler0, texCoord0 + vec2(-halfpixel.x * 2.0, 0.0) * blurOffset);
    sum += texture(Sampler0, texCoord0 + vec2(-halfpixel.x, halfpixel.y) * blurOffset) * 2.0;
    sum += texture(Sampler0, texCoord0 + vec2(0.0, halfpixel.y * 2.0) * blurOffset);
    sum += texture(Sampler0, texCoord0 + vec2(halfpixel.x, halfpixel.y) * blurOffset) * 2.0;
    sum += texture(Sampler0, texCoord0 + vec2(halfpixel.x * 2.0, 0.0) * blurOffset);
    sum += texture(Sampler0, texCoord0 + vec2(halfpixel.x, -halfpixel.y) * blurOffset) * 2.0;
    sum += texture(Sampler0, texCoord0 + vec2(0.0, -halfpixel.y * 2.0) * blurOffset);
    sum += texture(Sampler0, texCoord0 + vec2(-halfpixel.x, -halfpixel.y) * blurOffset) * 2.0;

    fragColor = sum / 12.0;
}

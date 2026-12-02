#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 3) in vec2 texCoord0;
layout(location = 0) in vec4 tint;

layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = texture(Sampler0, texCoord0) * tint;
    if (fragColor.a <= 0.0005) discard;
}

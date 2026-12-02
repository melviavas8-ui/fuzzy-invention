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

// Входы лого из света (упаковка — LogoGlowGuiRenderer). UV2 и Normal не используются, Java шлёт нули.
// vertexColor — акцент (a = альфа лого); texCoord — UV SDF-квадрата лого (окно вокруг глифа);
// energy — возбуждение от скорости мыши; flash — вспышка от удара лого о стенку;
// phase — накопленное время анимации в секундах.
layout(location = 2) out vec4 vertexColor;
layout(location = 0) out vec2 texCoord;
layout(location = 3) out float energy;
layout(location = 4) out float flash;
layout(location = 1) out float phase;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    texCoord = UV0;
    // Энергия и вспышка — в SHORT-канале overlay с шагом 1/10000.
    energy = float(UV1.x) / 10000.0;
    flash = float(UV1.y) / 10000.0;
    // Java интегрирует фазу сама (быстрее при движении мыши), поэтому ускорение не рвёт анимацию.
    phase = LineWidth;
}

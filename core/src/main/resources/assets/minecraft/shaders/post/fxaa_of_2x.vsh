#version 330
#extension GL_ARB_separate_shader_objects : require

// Copy of core/screenquad.vsh

// Added for FXAA
layout(std140) uniform SamplerInfo
{
    vec2 OutSize;
    vec2 InSize;
};

// Added for FXAA
layout(std140) uniform FxaaConfig
{
    float SubPixelShift;
    float SpanMax;
    float ReduceMul;
};

layout(location = 0) out vec2 texCoord;

// Added for FXAA
layout(location = 1) out vec4 posPos;

void main()
{
    vec2 uv = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2);
    vec4 pos = vec4(uv * vec2(2, 2) + vec2(-1, -1), 0, 1);

    gl_Position = pos;
    texCoord = uv;

    // Added for FXAA
    posPos.xy = texCoord.xy + (0.5/OutSize * vec2(0.5 - SubPixelShift));
    posPos.zw = texCoord.xy - (0.5/OutSize * vec2(0.5 + SubPixelShift));
    //
}

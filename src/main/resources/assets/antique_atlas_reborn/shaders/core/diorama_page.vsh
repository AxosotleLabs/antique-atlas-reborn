#version 330

// Готовая акварель на страницу (RenderPipeline 1.21.6+): GUI и книга в руке. Как core/position_tex_color.
// ATLAS_RENDERPEARL (26.3+): GLSL под Vulkan — явные location, у DynamicTransforms другой порядок полей.
#ifdef ATLAS_RENDERPEARL
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
#else
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
#endif
layout(std140) uniform Projection {
    mat4 ProjMat;
};

#ifdef ATLAS_RENDERPEARL
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 texCoord0;
layout(location = 1) out vec4 vertexColor;
#else
in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 texCoord0;
out vec4 vertexColor;
#endif

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord0 = UV0;
    vertexColor = Color;
}

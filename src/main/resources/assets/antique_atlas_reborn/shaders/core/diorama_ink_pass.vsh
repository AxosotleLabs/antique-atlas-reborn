#version 330

// Акварель диорамы на RenderPipeline (1.21.6+): полноэкранный треугольник по буферу композиции, как core/screenquad.
// ATLAS_RENDERPEARL (26.3+, GLSL собирается под Vulkan): явные location и gl_VertexIndex.
#ifdef ATLAS_RENDERPEARL
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) out vec2 texCoord;
#define VERTEX_ID gl_VertexIndex
#else
out vec2 texCoord;
#define VERTEX_ID gl_VertexID
#endif

void main() {
    vec2 uv = vec2((VERTEX_ID << 1) & 2, VERTEX_ID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
}

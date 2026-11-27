#version 330

// Готовая акварель диорамы на страницу (RenderPipeline 1.21.6+): blend (DST_COLOR, ZERO) — умножение на бумагу.
// То же, что diorama_blit.fsh, но униформы элемента GUI задать нельзя, поэтому они в цвете вершины:
// r — Mix (кроссфейд от прошлой композиции Sampler1 к новой Sampler0), a — Amount (сколько диорамы видно).
// Белый ничего не меняет, поэтому «меньше диорамы» = ближе к белому.
#ifdef ATLAS_RENDERPEARL
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;
#else
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
#endif

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

void main() {
    vec3 color = mix(texture(Sampler1, texCoord0).rgb, texture(Sampler0, texCoord0).rgb, vertexColor.r);
    fragColor = vec4(mix(vec3(1.0), color, vertexColor.a), 1.0);
}

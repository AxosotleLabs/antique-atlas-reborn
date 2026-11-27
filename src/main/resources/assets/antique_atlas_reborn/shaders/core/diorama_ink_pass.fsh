#version 330

// То же, что diorama_ink.fsh (старый GL-рендер), но для RenderPipeline 1.21.6+: униформы — один блок InkParams,
// рисуется полноэкранным треугольником, поэтому вне области карты и вместо discard отдаёт белый (буфер не чистится).
// Константы = diorama_ink.fsh — менять вместе.
#ifdef ATLAS_RENDERPEARL
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;
#else
in vec2 texCoord;
out vec4 fragColor;
#endif

uniform sampler2D DioramaSampler;
uniform sampler2D MaskSampler;

layout(std140) uniform InkParams {
    // область карты: left, top, right, bottom (GUI-пиксели буфера)
    vec4 Area;
    vec4 FadeRect;
    // круглая миникарта: центр, радиус и ширина затухания; радиус <= 0 — без круга
    vec4 Circle;
    vec2 GuiSize;
    vec2 MapCenter;
    vec2 MaskOffset;
    float PitchSin;
    float MaskScale;
    float FadeWidth;
};

// доля насыщенности, тёплый сдвиг и осветление (умножение на бумагу и так затемняет)
const float SATURATION = 0.75;
const vec3 WARM = vec3(1.05, 1.0, 0.88);
const float LIFT = 0.85;
const vec3 LUMA = vec3(0.299, 0.587, 0.114);

// размер текстуры маски в чанках (DioramaInkRenderer.MASK_SIZE) и сила неровности края
const float MASK_SIZE = 256.0;
const float EDGE_NOISE = 0.35;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float edgeFade(float distance) {
    return smoothstep(0.0, 1.0, clamp(distance / FadeWidth, 0.0, 1.0));
}

void main() {
    // v вверх, как у буферов: строка 0 текстуры — низ
    vec2 guiPos = vec2(texCoord.x, 1.0 - texCoord.y) * GuiSize;
    if (guiPos.x < Area.x || guiPos.x > Area.z || guiPos.y < Area.y || guiPos.y > Area.w) {
        fragColor = vec4(1.0);
        return;
    }

    // картинка диорамы сжата по Z в PitchSin раз — растягиваем её до мировых X/Z страницы
    vec2 uv = vec2(guiPos.x, MapCenter.y + (guiPos.y - MapCenter.y) * PitchSin) / GuiSize;
    uv.y = 1.0 - uv.y;
    vec4 diorama = texture(DioramaSampler, uv);
    if (diorama.a < 0.01) {
        fragColor = vec4(1.0);
        return;
    }

    float luma = dot(diorama.rgb, LUMA);
    vec3 color = mix(vec3(luma), diorama.rgb, SATURATION) * WARM;
    color = pow(clamp(color, 0.0, 1.0), vec3(LIFT));

    // только разведанное этим атласом: маска чанков (r), переход целиком внутри разведанного чанка;
    // g — проявление новых чанков по TileReveal, как у плоских тайлов
    vec2 maskUv = (guiPos - MapCenter) * MaskScale + MaskOffset;
    vec4 mask = texture(MaskSampler, maskUv);
    // неровный акварельный край: шум по клеткам 2x2 блока мира, привязан к миру и не дрожит при сдвиге
    float ragged = (hash(floor(maskUv * MASK_SIZE * 8.0)) - 0.5) * EDGE_NOISE;
    float explored = smoothstep(0.5, 1.0, clamp(mask.r + ragged * (1.0 - mask.r) * 2.0, 0.0, 1.0)) * mask.g;
    float fade = edgeFade(guiPos.x - FadeRect.x) * edgeFade(FadeRect.z - guiPos.x)
            * edgeFade(guiPos.y - FadeRect.y) * edgeFade(FadeRect.w - guiPos.y);
    if (Circle.z > 0.0) fade *= smoothstep(0.0, 1.0, clamp((Circle.z - distance(guiPos, Circle.xy)) / Circle.w, 0.0, 1.0));
    float amount = diorama.a * explored * fade;
    fragColor = vec4(mix(vec3(1.0), color, clamp(amount, 0.0, 1.0)), 1.0);
}

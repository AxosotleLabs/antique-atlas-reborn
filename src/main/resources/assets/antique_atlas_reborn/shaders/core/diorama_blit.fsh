#version 150

// Готовая акварель диорамы на страницу: рисуется с blendFunc(DST_COLOR, ZERO) — умножение на бумагу.
// Mix — кроссфейд от прошлой композиции к новой (тайлы допеклись, сменился слой),
// Amount — сколько диорамы видно: проявление при переходе с плоских тайлов, приглушение в режиме удаления.
// Белый ничего не меняет, поэтому «меньше диорамы» = ближе к белому.

uniform sampler2D CurrentSampler;
uniform sampler2D PreviousSampler;

uniform float Mix;
uniform float Amount;

in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec3 color = mix(texture(PreviousSampler, texCoord0).rgb, texture(CurrentSampler, texCoord0).rgb, Mix);
    fragColor = vec4(mix(vec3(1.0), color, Amount), 1.0);
}

package net.axolabs.antique_atlas_reborn.client.diorama;

/**
 * Униформы акварели (шейдер diorama_ink / diorama_ink_pass), все в GUI-пикселях буферов.
 * @param maskScale долей маски на GUI-пиксель
 * @param circleRadius радиус круглого окна, <= 0 — без круга
 */
public record InkParams(float left, float top, float right, float bottom,
                        float guiWidth, float guiHeight, float centerX, float centerY, float pitchSin,
                        float maskScale, float maskOffsetX, float maskOffsetY,
                        float fadeLeft, float fadeTop, float fadeRight, float fadeBottom, float fadeWidth,
                        float circleX, float circleY, float circleRadius, float circleFade) {
}

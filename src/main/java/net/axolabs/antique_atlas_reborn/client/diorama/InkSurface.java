package net.axolabs.antique_atlas_reborn.client.diorama;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.axolabs.antique_atlas_reborn.client.render.QuadBuffers;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * Видеопамять акварели одного {@link DioramaInkRenderer}: сырая диорама, композиция, прошлая композиция (кроссфейд)
 * и маска разведанного. Всё, что зависит от рендера версии MC, — здесь:
 * до 1.21.6 — {@link GlInkSurface} (TextureTarget, ShaderInstance, прямой GL),
 * с 1.21.6 — {@link GpuInkSurface} (GpuTexture, RenderPipeline, GuiRenderState).
 * Координаты — GUI-пиксели буферов, v текстур — вверх (строка 0 — низ), как у фреймбуферов GL.
 */
public interface InkSurface {
    /** Маска разведанного: тексель на чанк. */
    int MASK_SIZE = 256;

    /**
     * @param offscreen буферы не размером с окно: диорама рисуется своей GuiGraphics без scissor
     *                  (иначе — в экранных координатах GUI текущего кадра)
     */
    static InkSurface create(boolean offscreen) {
        //? if >=1.21.6 {
        /*return new GpuInkSurface();
        *///?} else {
        return new GlInkSurface(offscreen);
        //?}
    }

    /** @return true — буферы созданы или сменили размер (старое содержимое недействительно). */
    boolean ensure(int width, int height);

    /** Начало перерисовки: дальше — {@link #drawDiorama} и {@link #composite}, затем {@link #end}. */
    void begin(@Nullable GuiGraphics screen, float guiWidth, float guiHeight);

    /** Сырая диорама: буфер очищается в прозрачный, draw рисует в GuiGraphics с GUI-координатами буфера. */
    boolean drawDiorama(Predicate<GuiGraphics> draw);

    /** Маска (r — разведан, g — проявление) для заполнения; после — {@link #uploadMask}. */
    NativeImage mask();

    void uploadMask();

    /** Акварель из сырой диорамы и маски в композицию; вне области — белый. */
    void composite(InkParams params);

    void end();

    /** Композиция уходит в прошлую (для кроссфейда), прошлая станет новой. */
    void swap();

    /** Умножить композицию на GUI: прямоугольник (x0, y0)-(x1, y1) с UV (v вверх). */
    void blit(GuiGraphics graphics, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float mix, float amount);

    /** Композиция квадом в мире поверх страницы (книга в руке), UV 0..1. */
    void drawPage(PoseStack pose, QuadBuffers buffer, float x0, float y0, float x1, float y1, float mix, float amount);

    void close();
}

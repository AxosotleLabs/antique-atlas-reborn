package net.axolabs.antique_atlas_reborn.mixin.fabric;

import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Миникарта Diorama на Fabric висит на HudRenderCallback / HudElement — отменить её можно только здесь
 * (на NeoForge это делает событие слоя). Метод — render, с 26.1 — extractRenderState.
 * Без Diorama миксин просто не применяется.
 */
@Pseudo
@Mixin(targets = "dev.diorama.MinimapHud", remap = false)
public class DioramaHudMixin {

    @Inject(
            method = {"render", "extractRenderState"},
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void antique_atlas_reborn$hide(CallbackInfo ci) {
        if (DioramaUtil.hidesDioramaUi()) ci.cancel();
    }
}

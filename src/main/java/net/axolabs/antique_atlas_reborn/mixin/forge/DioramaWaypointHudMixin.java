package net.axolabs.antique_atlas_reborn.mixin.forge;

import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Метки Diorama на HUD (Forge 1.20.1) рисует их миксин в GameRenderer, а не оверлей GUI, —
 * отменяются здесь (миникарту глушит RenderGuiOverlayEvent). Без Diorama миксин просто не применяется.
 */
@Pseudo
@Mixin(targets = "dev.diorama.waypoint.WaypointHud", remap = false)
public class DioramaWaypointHudMixin {

    @Inject(
            method = "render",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void antique_atlas_reborn$hide(CallbackInfo ci) {
        if (DioramaUtil.hidesDioramaUi()) ci.cancel();
    }
}

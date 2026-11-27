package net.axolabs.antique_atlas_reborn.compat;

import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Вся работа с Curios (NeoForge, Forge). Грузится только если Curios установлен — из PlatformHelper лоадера. */
public final class CuriosCompat {

    private CuriosCompat() {
    }

    public static void registerAtlas() {
        CuriosApi.registerCurio(ItemRegistries.ATLAS.get(), new ICurioItem() {
            @Override
            public void curioTick(SlotContext ctx, ItemStack stack) {
                if (!(ctx.entity() instanceof ServerPlayer player)) return;
                if (!AccessoryUtil.ATLAS_SLOT.equals(ctx.identifier())) return;
                // атлас в руках важнее curios-слота
                if (AccessoryUtil.isAtlas(player.getMainHandItem()) || AccessoryUtil.isAtlas(player.getOffhandItem())) return;
                if (!isFirstAtlas(player, ctx.index())) return;
                AtlasItem.serverTick(stack, player);
            }
        });
    }

    public static ItemStack findAtlas(Player player) {
        var inv = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inv == null) return ItemStack.EMPTY;
        var handler = inv.getStacksHandler(AccessoryUtil.ATLAS_SLOT).orElse(null);
        if (handler == null) return ItemStack.EMPTY;

        var stacks = handler.getStacks();
        for (int i = 0; i < stacks.getSlots(); i++) {
            var stack = stacks.getStackInSlot(i);
            if (AccessoryUtil.isAtlas(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Тикает только первый атлас в слоте, иначе несколько атласов писали бы карту одновременно. */
    private static boolean isFirstAtlas(Player player, int index) {
        if (index == 0) return true;
        var inv = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inv == null) return false;
        var handler = inv.getStacksHandler(AccessoryUtil.ATLAS_SLOT).orElse(null);
        if (handler == null) return false;
        var stacks = handler.getStacks();
        for (int i = 0; i < index && i < stacks.getSlots(); i++) {
            if (AccessoryUtil.isAtlas(stacks.getStackInSlot(i))) return false;
        }
        return true;
    }
}

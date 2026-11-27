package net.axolabs.antique_atlas_reborn.compat;

import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.slot.SlotReference;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Вся работа с Accessories (Fabric) — аналог CuriosCompat. Грузится только если Accessories установлен.
 * Слот «atlas» объявлен датапаком: data/antique_atlas_reborn/accessories/, тег accessories:atlas.
 */
public final class AccessoriesCompat {

    private AccessoriesCompat() {
    }

    public static void registerAtlas() {
        AccessoriesAPI.registerAccessory(ItemRegistries.ATLAS.get(), new Accessory() {
            @Override
            public void tick(ItemStack stack, SlotReference reference) {
                if (!(reference.entity() instanceof ServerPlayer player)) return;
                if (!AccessoryUtil.ATLAS_SLOT.equals(reference.slotName())) return;
                // атлас в руках важнее слота
                if (AccessoryUtil.isAtlas(player.getMainHandItem()) || AccessoryUtil.isAtlas(player.getOffhandItem())) return;
                if (!isFirstAtlas(player, reference.slot())) return;
                AtlasItem.serverTick(stack, player);
            }
        });
    }

    public static ItemStack findAtlas(Player player) {
        var items = atlasSlots(player);
        if (items == null) return ItemStack.EMPTY;
        for (int i = 0; i < items.getContainerSize(); i++) {
            var stack = items.getItem(i);
            if (AccessoryUtil.isAtlas(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Тикает только первый атлас в слоте, иначе несколько атласов писали бы карту одновременно. */
    private static boolean isFirstAtlas(Player player, int index) {
        if (index == 0) return true;
        var items = atlasSlots(player);
        if (items == null) return false;
        for (int i = 0; i < index && i < items.getContainerSize(); i++) {
            if (AccessoryUtil.isAtlas(items.getItem(i))) return false;
        }
        return true;
    }

    private static @Nullable Container atlasSlots(Player player) {
        var capability = AccessoriesCapability.get(player);
        if (capability == null) return null;
        var container = capability.getContainers().get(AccessoryUtil.ATLAS_SLOT);
        return container != null ? container.getAccessories() : null;
    }
}

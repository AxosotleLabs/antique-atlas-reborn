package net.axolabs.antique_atlas_reborn.compat;

//? if >=26.1 {
/*import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.callback.TrinketCallback;
*///?} else {
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketsApi;
//?}
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Слот атласа через Trinkets (Fabric, где нет Accessories) — аналог AccessoriesCompat.
 * До 26.x API dev.emi.trinkets (Trinkets Canary / Continued / Updated 3.x), с 26.x — Trinkets Updated 4.x (eu.pb4.trinkets).
 * Слот «atlas/atlas» объявлен датапаком: data/trinkets/slots/atlas/, data/trinkets/entities/, тег trinkets:atlas/atlas.
 */
public final class TrinketsCompat {
    private static final String GROUP = "atlas";
    private static final String SLOT_ID = GROUP + "/" + AccessoryUtil.ATLAS_SLOT;


    private TrinketsCompat() {
    }

    //? if >=26.1 {
    /*public static void registerAtlas() {
        TrinketCallback.setCallback(ItemRegistries.ATLAS.get(), new TrinketCallback() {
            @Override
            public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
                if (slot.cosmetic() || !SLOT_ID.equals(slot.slotType().getId())) return;
                tickAtlas(stack, entity, slot.index());
            }
        });
    }

    private static @Nullable Container atlasSlots(Player player) {
        var attachment = TrinketsApi.getAttachment(player);
        return attachment != null ? attachment.getInventory(SLOT_ID) : null;
    }
    *///?} else {
    public static void registerAtlas() {
        TrinketsApi.registerTrinket(ItemRegistries.ATLAS.get(), new Trinket() {
            @Override
            public void tick(ItemStack stack, SlotReference slot, LivingEntity entity) {
                if (!SLOT_ID.equals(slot.inventory().getSlotType().getId())) return;
                tickAtlas(stack, entity, slot.index());
            }
        });
    }

    private static @Nullable Container atlasSlots(Player player) {
        return TrinketsApi.getTrinketComponent(player)
                .map(component -> component.getInventory().get(GROUP))
                .map(group -> group.get(AccessoryUtil.ATLAS_SLOT))
                .orElse(null);
    }
    //?}

    public static ItemStack findAtlas(Player player) {
        var items = atlasSlots(player);
        if (items == null) return ItemStack.EMPTY;
        for (int i = 0; i < items.getContainerSize(); i++) {
            var stack = items.getItem(i);
            if (AccessoryUtil.isAtlas(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static void tickAtlas(ItemStack stack, LivingEntity entity, int index) {
        if (!(entity instanceof ServerPlayer player)) return;
        // атлас в руках важнее слота
        if (AccessoryUtil.isAtlas(player.getMainHandItem()) || AccessoryUtil.isAtlas(player.getOffhandItem())) return;
        if (!isFirstAtlas(player, index)) return;
        AtlasItem.serverTick(stack, player);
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
}

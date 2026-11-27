package net.axolabs.antique_atlas_reborn.item;

import net.axolabs.antique_atlas_reborn.data.AtlasIdData;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.register.DataComponentRegistries;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.ui.screen.AtlasScreen;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
/*import net.minecraft.world.InteractionResult;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
//?}
//? if >=1.21.5 {
/*import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * Атлас пишет карту, только когда активен: главная рука > вторая рука > первый атлас в Curios-слоте "atlas".
 * Тик из Curios-слота регистрирует {@link net.axolabs.antique_atlas_reborn.compat.CuriosCompat}, если Curios установлен.
 */
public class AtlasItem extends Item {
    private static final Component MAGIC_TOOLTIP = Component.translatable("item.antique_atlas_reborn.atlas.magic").withStyle(ChatFormatting.DARK_PURPLE);

    public AtlasItem(Item.Properties properties) {
        super(properties);
    }

    // данные атласа в стеке: с 1.20.5 — data components, в 1.20.1 — NBT стека (ключи как имена компонентов)
    //? if <1.20.5 {
    /*private static final String TAG_ATLAS = "atlas_component";
    private static final String TAG_MAGIC = "magic";
    *///?}

    public static int getAtlasID(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.getOrDefault(DataComponentRegistries.ATLAS_COMPONENT.get(), 0);
        //?} else {
        /*return stack.getTag() != null ? stack.getTag().getInt(TAG_ATLAS) : 0;
        *///?}
    }

    public static void setAtlasID(ItemStack stack, int atlasId) {
        //? if >=1.20.5 {
        stack.set(DataComponentRegistries.ATLAS_COMPONENT.get(), atlasId);
        //?} else {
        /*stack.getOrCreateTag().putInt(TAG_ATLAS, atlasId);
        *///?}
    }

    public static boolean isMagic(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.has(DataComponentRegistries.MAGIC.get());
        //?} else {
        /*return stack.getTag() != null && stack.getTag().getBoolean(TAG_MAGIC);
        *///?}
    }

    public static void setMagic(ItemStack stack, boolean magic) {
        //? if >=1.20.5 {
        if (magic) stack.set(DataComponentRegistries.MAGIC.get(), net.minecraft.util.Unit.INSTANCE);
        else stack.remove(DataComponentRegistries.MAGIC.get());
        //?} else {
        /*if (magic) stack.getOrCreateTag().putBoolean(TAG_MAGIC, true);
        else if (stack.getTag() != null) stack.getTag().remove(TAG_MAGIC);
        *///?}
    }

    /** Своё имя атласа (переименование на наковальне) — на копию. */
    public static void copyCustomName(ItemStack from, ItemStack to) {
        //? if >=1.20.5 {
        var name = from.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        if (name != null) to.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, name);
        //?} else {
        /*if (from.hasCustomHoverName()) to.setHoverName(from.getHoverName());
        *///?}
    }

    public static ItemStack of(int atlasId) {
        var stack = new ItemStack(ItemRegistries.ATLAS.get());
        setAtlasID(stack, atlasId);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        int id = getAtlasID(stack);
        return id != 0 ? Component.translatable(getDescriptionId(), id) : Component.translatable(getDescriptionId() + ".zero");
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isMagic(stack) || super.isFoil(stack);
    }

    //? if >=1.21.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (isMagic(stack)) tooltip.accept(MAGIC_TOOLTIP);
    }
    *///?} elif >=1.20.5 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isMagic(stack)) tooltip.add(MAGIC_TOOLTIP);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (isMagic(stack)) tooltip.add(MAGIC_TOOLTIP);
    }
    *///?}

    //? if >=1.21.2 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) AtlasScreen.openAtlasGUI(player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level.isClientSide()) AtlasScreen.openAtlasGUI(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    //?}

    //? if >=1.21.5 {
    /*@Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (!(entity instanceof ServerPlayer player)) return;
    *///?} else {
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
    //?}
        // selected тут ненадёжен: для второй руки (слот 0 своего отсека) он тоже бывает true
        var main = player.getMainHandItem();
        if (main == stack) {
            serverTick(stack, player);
            return;
        }
        if (player.getOffhandItem() == stack && !AccessoryUtil.isAtlas(main)) serverTick(stack, player);
    }

    /** Серверная запись карты активным атласом: выдать id, синхронизировать, сканировать чанки. */
    public static void serverTick(ItemStack stack, ServerPlayer player) {
        var level = (ServerLevel) player.level();
        int atlasId = getAtlasID(stack);
        if (atlasId == 0) {
            atlasId = AtlasIdData.next(level);
            setAtlasID(stack, atlasId);
        }

        var data = AtlasStorage.TILES.getData(atlasId, level);
        if (!data.isSyncedToPlayer(player)) data.syncToPlayer(atlasId, player);

        var markers = AtlasStorage.MARKERS.getMarkersData(atlasId, level);
        if (markers != null && !markers.isSyncedOnPlayer(player)) markers.syncToPlayer(atlasId, player);

        AtlasStorage.SCANNER.tick(atlasId, data, player);
    }
}

package net.axolabs.antique_atlas_reborn.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Всё, что общему коду нужно от лоадера. Реализацию ставит точка входа лоадера первой строкой
 * ({@code platform/neoforge}, {@code platform/fabric}); обратное направление — события лоадера —
 * вызывает общие обработчики из {@code event/} напрямую.
 */
public final class Platform {
    private static PlatformHelper helper;


    private Platform() {
    }

    public static void init(PlatformHelper impl) {
        helper = impl;
    }

    public static boolean isModLoaded(String modid) {
        return helper.isModLoaded(modid);
    }

    public static boolean isPhysicalClient() {
        return helper.isPhysicalClient();
    }

    /** Папка config/ игры (клиента или сервера). */
    public static Path getConfigDir() {
        return helper.getConfigDir();
    }

    /** Текущий сервер (на клиенте — встроенный), null вне мира. */
    public static @Nullable MinecraftServer getServer() {
        return helper.getServer();
    }

    /** На физическом клиенте всё, что не поток встроенного сервера, — клиентская сторона. */
    public static boolean isClientThread() {
        if (!isPhysicalClient()) return false;
        var server = getServer();
        return server == null || !server.isSameThread();
    }

    public static <R, T extends R> RegistryEntry<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> factory) {
        return helper.register(registry, name, factory);
    }

    /** Свой синхронизируемый реестр со значением по умолчанию; maxId учитывает только NeoForge. */
    public static <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, ResourceLocation defaultKey, int maxId) {
        return helper.createRegistry(key, defaultKey, maxId);
    }

    public static <T extends AbstractContainerMenu> MenuType<T> createMenuType(MenuFactory<T> factory) {
        return helper.createMenuType(factory);
    }

    public static <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
        return helper.createBlockEntityType(factory, blocks);
    }

    /** Открывает меню блока; позиция уходит клиенту в {@link MenuFactory}. */
    public static void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        helper.openMenu(player, provider, pos);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        helper.sendToServer(payload);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        helper.sendToPlayer(player, payload);
    }

    /** Атлас в слоте Curios / Accessories / Trinkets; пусто, если мода слотов нет. */
    public static ItemStack findSlotAtlas(Player player) {
        return helper.findSlotAtlas(player);
    }

    @FunctionalInterface
    public interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    @FunctionalInterface
    public interface MenuFactory<T extends AbstractContainerMenu> {
        T create(int id, Inventory inventory, BlockPos pos);
    }
}

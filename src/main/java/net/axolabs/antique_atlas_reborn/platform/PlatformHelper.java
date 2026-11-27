package net.axolabs.antique_atlas_reborn.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Supplier;

/** Реализация {@link Platform} для конкретного лоадера. */
public interface PlatformHelper {

    boolean isModLoaded(String modid);

    boolean isPhysicalClient();

    Path getConfigDir();

    @Nullable MinecraftServer getServer();

    <R, T extends R> RegistryEntry<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> factory);

    <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, ResourceLocation defaultKey, int maxId);

    <T extends AbstractContainerMenu> MenuType<T> createMenuType(Platform.MenuFactory<T> factory);

    <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks);

    void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos);

    void sendToServer(CustomPacketPayload payload);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    ItemStack findSlotAtlas(Player player);
}

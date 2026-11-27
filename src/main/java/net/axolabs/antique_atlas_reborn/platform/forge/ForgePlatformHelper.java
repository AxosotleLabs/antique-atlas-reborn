package net.axolabs.antique_atlas_reborn.platform.forge;

import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.legacy.CustomPacketPayload;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.PlatformHelper;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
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
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

//? if curios {
import net.axolabs.antique_atlas_reborn.compat.CuriosCompat;
//?}

/**
 * Forge 1.20.1. Свои реестры (метки) — обычные DefaultedMappedRegistry с регистрацией сразу: id в них раздаются
 * в одном порядке на клиенте и сервере, синхронизация Forge им не нужна. Пакеты — сырые custom payload по id типа.
 */
public class ForgePlatformHelper implements PlatformHelper {
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new LinkedHashMap<>();
    private final Map<ResourceKey<?>, Registry<?>> ownRegistries = new HashMap<>();
    private final boolean curios = ModList.get().isLoaded(AccessoryUtil.CURIOS);


    public void registerAll(IEventBus modEventBus) {
        registers.values().forEach(register -> register.register(modEventBus));
    }

    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modid) {
        return ModList.get().isLoaded(modid);
    }

    @Override
    public boolean isPhysicalClient() {
        return FMLEnvironment.dist.isClient();
    }

    @Override
    public @Nullable MinecraftServer getServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> RegistryEntry<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> factory) {
        var id = AntiqueAtlasReborn.prefix(name);
        var own = (Registry<R>) ownRegistries.get(registry);
        if (own != null) {
            var value = Registry.register(own, id, factory.get());
            return new RegistryEntry<>(id, () -> value);
        }
        var register = (DeferredRegister<R>) registers.computeIfAbsent(registry,
                key -> DeferredRegister.create((ResourceKey<Registry<R>>) registry, AntiqueAtlasReborn.MODID));
        var object = register.register(name, factory);
        return new RegistryEntry<>(id, () -> (T) object.get());
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, ResourceLocation defaultKey, int maxId) {
        var registry = new DefaultedMappedRegistry<>(defaultKey.toString(), key, Lifecycle.stable(), false);
        ownRegistries.put(key, registry);
        return registry;
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createMenuType(Platform.MenuFactory<T> factory) {
        return IForgeMenuType.create((id, inventory, buf) -> factory.create(id, inventory, buf.readBlockPos()));
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks) {
        return BlockEntityType.Builder.of(factory::create, blocks).build(null);
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        NetworkHooks.openScreen(player, provider, pos);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(new ServerboundCustomPayloadPacket(payload.type().id(), encode(payload)));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        player.connection.send(new ClientboundCustomPayloadPacket(payload.type().id(), encode(payload)));
    }

    @Override
    public ItemStack findSlotAtlas(Player player) {
        //? if curios {
        return curios ? CuriosCompat.findAtlas(player) : ItemStack.EMPTY;
        //?} else {
        /*return ItemStack.EMPTY;
        *///?}
    }

    private static FriendlyByteBuf encode(CustomPacketPayload payload) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        ForgePacketRegistrar.encode(payload, buf);
        return buf;
    }
}

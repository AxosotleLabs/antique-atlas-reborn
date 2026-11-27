package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
//? if accessories {
import net.axolabs.antique_atlas_reborn.compat.AccessoriesCompat;
//?}
//? if trinkets {
/*import net.axolabs.antique_atlas_reborn.compat.TrinketsCompat;
*///?}
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.PlatformHelper;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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
//? if >=1.21.2 {
/*import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
*///?}
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Supplier;

public class FabricPlatformHelper implements PlatformHelper {
    public static final FabricPlatformHelper INSTANCE = new FabricPlatformHelper();

    private final boolean accessories = FabricLoader.getInstance().isModLoaded(AccessoryUtil.ACCESSORIES);
    private final boolean trinkets = FabricLoader.getInstance().isModLoaded(AccessoryUtil.TRINKETS);
    private @Nullable MinecraftServer server;


    private FabricPlatformHelper() {
    }

    /** Ставится из FabricEvents по жизненному циклу сервера (аналог ServerLifecycleHooks NeoForge). */
    public void setServer(@Nullable MinecraftServer server) {
        this.server = server;
    }

    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String modid) {
        return FabricLoader.getInstance().isModLoaded(modid);
    }

    @Override
    public boolean isPhysicalClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public @Nullable MinecraftServer getServer() {
        return server;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> RegistryEntry<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> factory) {
        //? if >=1.21.2 {
        /*var target = (Registry<R>) BuiltInRegistries.REGISTRY.getValue(registry.location());
        *///?} else {
        var target = (Registry<R>) BuiltInRegistries.REGISTRY.get(registry.location());
        //?}
        if (target == null) throw new IllegalStateException("Unknown registry: " + registry.location());
        var id = AntiqueAtlasReborn.prefix(name);
        var value = Registry.register(target, id, factory.get());
        return new RegistryEntry<>(id, () -> value);
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, ResourceLocation defaultKey, int maxId) {
        return FabricRegistryBuilder.createDefaulted(key, defaultKey)
                .attribute(RegistryAttribute.SYNCED)
                .buildAndRegister();
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createMenuType(Platform.MenuFactory<T> factory) {
        //? if >=1.20.5 {
        return new ExtendedScreenHandlerType<>(factory::create, BlockPos.STREAM_CODEC);
        //?} else {
        /*return new ExtendedScreenHandlerType<>((id, inventory, buf) -> factory.create(id, inventory, buf.readBlockPos()));
        *///?}
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks) {
        //? if >=1.21.2 {
        /*return FabricBlockEntityTypeBuilder.<T>create(factory::create, blocks).build();
        *///?} else {
        return BlockEntityType.Builder.of(factory::create, blocks).build(null);
        //?}
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        //? if >=1.20.5 {
        player.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer player) {
                return pos;
            }
        //?} else {
        /*player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer player, net.minecraft.network.FriendlyByteBuf buf) {
                buf.writeBlockPos(pos);
            }
        *///?}

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return provider.createMenu(id, inventory, player);
            }
        });
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        //? if >=1.20.5 {
        ClientPlayNetworking.send(payload);
        //?} else {
        /*ClientPlayNetworking.send(payload.type().id(), FabricPacketRegistrar.encode(payload));
        *///?}
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        //? if >=1.20.5 {
        ServerPlayNetworking.send(player, payload);
        //?} else {
        /*ServerPlayNetworking.send(player, payload.type().id(), FabricPacketRegistrar.encode(payload));
        *///?}
    }

    @Override
    public ItemStack findSlotAtlas(Player player) {
        // компат трогаем только при установленном моде слотов, иначе его классов нет в рантайме
        //? if accessories {
        if (accessories) return AccessoriesCompat.findAtlas(player);
        //?}
        //? if trinkets {
        /*if (trinkets) return TrinketsCompat.findAtlas(player);
        *///?}
        return ItemStack.EMPTY;
    }
}

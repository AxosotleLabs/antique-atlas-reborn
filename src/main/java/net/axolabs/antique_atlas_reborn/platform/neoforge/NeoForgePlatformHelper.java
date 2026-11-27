package net.axolabs.antique_atlas_reborn.platform.neoforge;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
//? if curios {
import net.axolabs.antique_atlas_reborn.compat.CuriosCompat;
//?}
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.PlatformHelper;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class NeoForgePlatformHelper implements PlatformHelper {
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new LinkedHashMap<>();
    private final List<Registry<?>> registries = new ArrayList<>();
    private final boolean curios = ModList.get().isLoaded(AccessoryUtil.CURIOS);


    /** Отдаёт накопленные DeferredRegister-ы и свои реестры шине мода; после AntiqueAtlasReborn.init. */
    public void registerAll(IEventBus modEventBus) {
        registers.values().forEach(register -> register.register(modEventBus));
        modEventBus.addListener(NewRegistryEvent.class, event -> registries.forEach(event::register));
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
        //? if >=1.21.9 {
        /*return FMLEnvironment.getDist().isClient();
        *///?} else {
        return FMLEnvironment.dist.isClient();
        //?}
    }

    @Override
    public @Nullable MinecraftServer getServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> RegistryEntry<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> factory) {
        var register = (DeferredRegister<R>) registers.computeIfAbsent(registry, key -> DeferredRegister.create(registry, AntiqueAtlasReborn.MODID));
        var holder = register.register(name, factory);
        return new RegistryEntry<>(holder.getId(), () -> (T) holder.get());
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, ResourceLocation defaultKey, int maxId) {
        var registry = new RegistryBuilder<>(key)
                .defaultKey(defaultKey)
                .sync(true)
                .maxId(maxId)
                .create();
        registries.add(registry);
        return registry;
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createMenuType(Platform.MenuFactory<T> factory) {
        return IMenuTypeExtension.create((id, inventory, buf) -> factory.create(id, inventory, buf.readBlockPos()));
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks) {
        //? if >=1.21.2 {
        /*return new BlockEntityType<>(factory::create, blocks);
        *///?} else {
        return BlockEntityType.Builder.of(factory::create, blocks).build(null);
        //?}
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        player.openMenu(provider, pos);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        //? if >=1.21.9 {
        /*net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
        *///?} else {
        PacketDistributor.sendToServer(payload);
        //?}
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public ItemStack findSlotAtlas(Player player) {
        // CuriosCompat трогаем только при установленном Curios, иначе его классов нет в рантайме
        //? if curios {
        return curios ? CuriosCompat.findAtlas(player) : ItemStack.EMPTY;
        //?} else {
        /*return ItemStack.EMPTY;
        *///?}
    }
}

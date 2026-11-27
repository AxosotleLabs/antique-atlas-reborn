package net.axolabs.antique_atlas_reborn.block;

import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.data.AtlasIdData;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.register.BlockEntityRegistries;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.ui.menu.MapTableMenu;
import net.axolabs.antique_atlas_reborn.util.MapUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

import java.util.List;

/**
 * Картографический стол:
 * атлас + пустой атлас → копия атласа (новый id, пустой атлас тратится);
 * атлас + атлас → второй вливается в первый;
 * атлас + заполненная карта → метки с карты переносятся в атлас, карта тратится;
 * атлас + волшебная карта Twilight Forest → тот же атлас становится волшебным, карта тратится
 * (TF необязателен: карта сравнивается только по id предмета).
 * В слоте результата лежит превью, реальный результат собирается в момент забора (craft).
 */
public class MapTableBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT_A = 0;
    public static final int INPUT_B = 1;
    public static final int RESULT = 2;
    public static final int SLOTS = 3;

    public static final ResourceLocation MAGIC_MAP = ResourceLocation.fromNamespaceAndPath("twilightforest", "magic_map");
    public static final ResourceLocation FILLED_MAGIC_MAP = ResourceLocation.fromNamespaceAndPath("twilightforest", "filled_magic_map");

    //TODO свет от фонаря
    private final MapTableItems items = new MapTableItems(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            MapTableBlockEntity.this.setChanged();
            if (slot != RESULT) updatePreview();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot != RESULT && isInput(stack);
        }
    };


    public MapTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistries.MAP_TABLE.get(), pos, state);
    }

    public MapTableItems getItems() {
        return items;
    }

    public static boolean isFilledAtlas(ItemStack stack) {
        return stack.is(ItemRegistries.ATLAS.get());
    }

    public static boolean isEmptyAtlas(ItemStack stack) {
        return stack.is(ItemRegistries.EMPTY_ATLAS.get());
    }

    /** Волшебная карта TF (пустая или заполненная) — по id, без классов TF. */
    public static boolean isMagicMap(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.equals(FILLED_MAGIC_MAP) || id.equals(MAGIC_MAP);
    }

    public static boolean isInput(ItemStack stack) {
        return isFilledAtlas(stack) || isEmptyAtlas(stack) || stack.is(Items.FILLED_MAP) || isMagicMap(stack);
    }

    public static Mode getMode(ItemStack a, ItemStack b) {
        // два экземпляра одного атласа сливать бессмысленно — один бы просто пропал
        if (isFilledAtlas(a) && isFilledAtlas(b)) return AtlasItem.getAtlasID(a) != AtlasItem.getAtlasID(b) ? Mode.MERGE : Mode.NONE;
        if (isFilledAtlas(a) && isEmptyAtlas(b) || isFilledAtlas(b) && isEmptyAtlas(a)) return Mode.COPY;
        if (isFilledAtlas(a) && b.is(Items.FILLED_MAP) || isFilledAtlas(b) && a.is(Items.FILLED_MAP)) return Mode.IMPORT_MAP;
        if (isFilledAtlas(a) && isMagicMap(b)) return AtlasItem.isMagic(a) ? Mode.NONE : Mode.MAGIC;
        if (isFilledAtlas(b) && isMagicMap(a)) return AtlasItem.isMagic(b) ? Mode.NONE : Mode.MAGIC;
        return Mode.NONE;
    }

    public Mode getMode() {
        return getMode(items.getItem(INPUT_A), items.getItem(INPUT_B));
    }

    /**
     * Превращает забранное превью в настоящий атлас и тратит входы. Только на сервере.
     */
    public void craft(ServerPlayer player, ItemStack result) {
        if (level == null || level.isClientSide()) return;
        var a = items.getItem(INPUT_A);
        var b = items.getItem(INPUT_B);

        switch (getMode(a, b)) {
            case COPY -> {
                var source = isFilledAtlas(a) ? a : b;
                var id = AtlasIdData.next(level);
                mergeDataFrom(level, source, id);
                writeResult(result, id, source);
                items.removeItem(isEmptyAtlas(a) ? INPUT_A : INPUT_B, 1);
                syncAtlas(player, id);
            }
            case MERGE -> {
                var id = AtlasItem.getAtlasID(a);
                mergeDataFrom(level, b, id);
                writeResult(result, id, a);
                if (AtlasItem.isMagic(b)) AtlasItem.setMagic(result, true);
                items.removeItem(INPUT_A, 1);
                items.removeItem(INPUT_B, 1);
                syncAtlas(player, id);
            }
            case IMPORT_MAP -> {
                var atlas = isFilledAtlas(a) ? a : b;
                var map = isFilledAtlas(a) ? b : a;
                var id = AtlasItem.getAtlasID(atlas);
                MapUtil.importFilledMapMarkers(level, map, id);
                writeResult(result, id, atlas);
                items.removeItem(INPUT_A, 1);
                items.removeItem(INPUT_B, 1);
                syncAtlas(player, id);
            }
            case MAGIC -> {
                var atlas = isFilledAtlas(a) ? a : b;
                var id = AtlasItem.getAtlasID(atlas);
                writeResult(result, id, atlas);
                AtlasItem.setMagic(result, true);
                items.removeItem(INPUT_A, 1);
                items.removeItem(INPUT_B, 1);
                syncAtlas(player, id);
            }
            case NONE -> {
            }
        }
    }

    public void dropAll(Level level, BlockPos pos) {
        for (int i = 0; i < RESULT; i++) {
            var stack = items.getItem(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
            items.setItem(i, ItemStack.EMPTY);
        }
        items.setItem(RESULT, ItemStack.EMPTY);
    }

    public static void mergeDataFrom(Level level, ItemStack source, int destId) {
        var sourceId = AtlasItem.getAtlasID(source);
        if (sourceId == destId) return;

        var destTiles = AtlasStorage.TILES.getData(destId, level);
        var sourceTiles = AtlasStorage.TILES.getData(sourceId, level);
        if (destTiles != null && sourceTiles != null && destTiles != sourceTiles) {
            for (var dim : sourceTiles.getVisitedWorlds()) {
                destTiles.getWorldData(dim).addData(sourceTiles.getWorldData(dim));
            }
            destTiles.setDirty();
            // addData не шлёт тайлы уже синхронизированным игрокам — пересылаем атлас целиком
            for (var player : List.copyOf(destTiles.getSyncedPlayers())) destTiles.syncToPlayer(destId, player);
        }

        var destMarkers = AtlasStorage.MARKERS.getMarkersData(destId, level);
        var sourceMarkers = AtlasStorage.MARKERS.getMarkersData(sourceId, level);
        if (destMarkers != null && sourceMarkers != null && destMarkers != sourceMarkers) {
            for (var dim : sourceMarkers.getVisitedDimensions()) {
                for (var m : sourceMarkers.getMarkersDataInWorld(dim).getAllMarkers()) {
                    destMarkers.createAndSaveMarker(m.getType(), dim, m.getX(), m.getZ(), m.isVisibleAhead(), m.getLabel(), m.getColor());
                }
            }
            destMarkers.setDirty();
            for (var player : List.copyOf(destMarkers.getSyncedPlayers())) destMarkers.syncToPlayer(destId, player);
        }
    }

    private void updatePreview() {
        if (level == null || level.isClientSide()) return;
        var result = items.getItem(RESULT);
        var mode = getMode();
        if (mode == Mode.NONE) {
            if (!result.isEmpty()) items.setItem(RESULT, ItemStack.EMPTY);
            return;
        }
        // превью волшебного атласа блестит — пересобираем, если волшебство результата сменилось
        var magic = isMagicResult(mode, items.getItem(INPUT_A), items.getItem(INPUT_B));
        if (!result.isEmpty() && AtlasItem.isMagic(result) == magic) return;
        var preview = new ItemStack(ItemRegistries.ATLAS.get());
        if (magic) AtlasItem.setMagic(preview, true);
        items.setItem(RESULT, preview);
    }

    private static boolean isMagicResult(Mode mode, ItemStack a, ItemStack b) {
        return switch (mode) {
            case MAGIC -> true;
            case COPY -> AtlasItem.isMagic(isFilledAtlas(a) ? a : b);
            case MERGE -> AtlasItem.isMagic(a) || AtlasItem.isMagic(b);
            case IMPORT_MAP -> AtlasItem.isMagic(isFilledAtlas(a) ? a : b);
            case NONE -> false;
        };
    }

    /** id, имя и волшебство берутся у исходного атласа. */
    private static void writeResult(ItemStack result, int id, ItemStack nameSource) {
        AtlasItem.setAtlasID(result, id);
        AtlasItem.copyCustomName(nameSource, result);
        AtlasItem.setMagic(result, AtlasItem.isMagic(nameSource));
    }

    private void syncAtlas(ServerPlayer player, int id) {
        var tiles = AtlasStorage.TILES.getData(id, level);
        if (tiles != null && !tiles.isEmpty()) tiles.syncToPlayer(id, player);
        var markers = AtlasStorage.MARKERS.getMarkersData(id, level);
        if (markers != null && !markers.isEmpty()) markers.syncToPlayer(id, player);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + AntiqueAtlasReborn.MODID + ".map_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MapTableMenu(id, inventory, this);
    }

    //? if >=1.21.6 {
    /*@Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        items.save(output.child("Items"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("Items").ifPresentOrElse(items::load, items::clearContent);
    }
    *///?} elif >=1.20.5 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put("Items", items.save(provider));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        items.load(provider, NbtUtil.getCompound(tag, "Items"));
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.save(null));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.load(null, NbtUtil.getCompound(tag, "Items"));
    }
    *///?}

    //? if >=1.21.5 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) dropAll(level, pos);
    }
    *///?}

    public enum Mode {
        NONE, COPY, MERGE, IMPORT_MAP, MAGIC
    }
}

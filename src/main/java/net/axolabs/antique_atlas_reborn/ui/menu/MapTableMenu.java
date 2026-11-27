package net.axolabs.antique_atlas_reborn.ui.menu;

import net.axolabs.antique_atlas_reborn.block.MapTableBlockEntity;
import net.axolabs.antique_atlas_reborn.block.MapTableItems;
import net.axolabs.antique_atlas_reborn.register.BlockRegistries;
import net.axolabs.antique_atlas_reborn.register.MenuRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class MapTableMenu extends AbstractContainerMenu {
    private static final int RESULT = MapTableBlockEntity.RESULT;
    private static final int INV_START = MapTableBlockEntity.SLOTS;

    private final @Nullable MapTableBlockEntity table;
    private final ContainerLevelAccess access;


    public MapTableMenu(int id, Inventory inventory, @Nullable MapTableBlockEntity table) {
        this(id, inventory, table, table != null ? table.getItems() : new MapTableItems(MapTableBlockEntity.SLOTS), access(table));
    }

    /** Клиентская сторона: позицию стола присылает сервер при открытии. */
    public MapTableMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, inventory.player.level().getBlockEntity(pos) instanceof MapTableBlockEntity table ? table : null);
    }

    private MapTableMenu(int id, Inventory inventory, @Nullable MapTableBlockEntity table, MapTableItems items, ContainerLevelAccess access) {
        super(MenuRegistries.MAP_TABLE_MENU.get(), id);
        this.table = table;
        this.access = access;

        addSlot(new Slot(items, MapTableBlockEntity.INPUT_A, 84, 30));
        addSlot(new Slot(items, MapTableBlockEntity.INPUT_B, 84, 53));
        addSlot(new ResultSlot(items, 119, 43));
        addPlayerSlots(inventory, 36, 92);
    }

    @Override
    public boolean stillValid(Player player) {
        if (table == null) return false;
        if (access == ContainerLevelAccess.NULL) return !table.isRemoved();
        return stillValid(access, player, BlockRegistries.MAP_TABLE.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != RESULT && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        if (index == RESULT) {
            // атлас не стакается — нужен свободный слот, иначе результат некуда положить
            if (!slot.mayPickup(player) || player.getInventory().getFreeSlot() < 0) return ItemStack.EMPTY;
            var result = slot.remove(1);
            slot.onTake(player, result);
            moveItemStackTo(result, INV_START, slots.size(), true);
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var copy = stack.copy();
        if (index < INV_START) {
            if (!moveItemStackTo(stack, INV_START, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!MapTableBlockEntity.isInput(stack) || !moveItemStackTo(stack, 0, RESULT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    private static ContainerLevelAccess access(@Nullable MapTableBlockEntity table) {
        if (table == null || table.getLevel() == null || table.getLevel().isClientSide()) return ContainerLevelAccess.NULL;
        return ContainerLevelAccess.create(table.getLevel(), table.getBlockPos());
    }

    private void addPlayerSlots(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, left + col * 18, top + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, left + col * 18, top + 58));
    }

    private final class ResultSlot extends Slot {

        ResultSlot(MapTableItems items, int x, int y) {
            super(items, RESULT, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return MapTableBlockEntity.getMode(container.getItem(MapTableBlockEntity.INPUT_A),
                    container.getItem(MapTableBlockEntity.INPUT_B)) != MapTableBlockEntity.Mode.NONE;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (table != null && player instanceof ServerPlayer sp) table.craft(sp, stack);
            super.onTake(player, stack);
        }
    }
}

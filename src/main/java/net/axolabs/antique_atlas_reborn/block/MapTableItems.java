package net.axolabs.antique_atlas_reborn.block;

import net.axolabs.antique_atlas_reborn.util.NbtUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.6 {
/*import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Слоты стола карт на ванильном {@link Container} — без item-capability лоадера.
 * Формат NBT как у ItemStackHandler NeoForge ({@code {Items: [{Slot, ...}], Size}}), чтобы старые миры читались.
 */
public class MapTableItems implements Container {
    private final NonNullList<ItemStack> stacks;


    public MapTableItems(int size) {
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    /** Слот изменился (положили, забрали, поменяли). */
    protected void onContentsChanged(int slot) {
    }

    @Override
    public int getContainerSize() {
        return stacks.size();
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        var stack = stacks.get(slot);
        if (stack.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        var removed = stack.split(amount);
        onContentsChanged(slot);
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        var stack = stacks.get(slot);
        stacks.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        onContentsChanged(slot);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        stacks.replaceAll(stack -> ItemStack.EMPTY);
    }

    //? if >=1.21.6 {
    /*public void save(ValueOutput output) {
        var list = output.list("Items", ItemStackWithSlot.CODEC);
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) list.add(new ItemStackWithSlot(i, stacks.get(i)));
        }
        output.putInt("Size", stacks.size());
    }

    public void load(ValueInput input) {
        clearContent();
        for (var item : input.listOrEmpty("Items", ItemStackWithSlot.CODEC)) {
            if (item.isValidInContainer(stacks.size())) stacks.set(item.slot(), item.stack());
        }
    }
    *///?} else {
    public CompoundTag save(HolderLookup.Provider provider) {
        var list = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            var stack = stacks.get(i);
            if (stack.isEmpty()) continue;
            var itemTag = new CompoundTag();
            itemTag.putInt("Slot", i);
            //? if >=1.20.5 {
            list.add(stack.save(provider, itemTag));
            //?} else {
            /*list.add(stack.save(itemTag));
            *///?}
        }
        var tag = new CompoundTag();
        tag.put("Items", list);
        tag.putInt("Size", stacks.size());
        return tag;
    }

    public void load(HolderLookup.Provider provider, CompoundTag tag) {
        clearContent();
        var list = NbtUtil.getList(tag, "Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var itemTag = NbtUtil.getCompound(list, i);
            var slot = NbtUtil.getInt(itemTag, "Slot");
            if (slot < 0 || slot >= stacks.size()) continue;
            //? if >=1.20.5 {
            stacks.set(slot, ItemStack.parse(provider, itemTag).orElse(ItemStack.EMPTY));
            //?} else {
            /*stacks.set(slot, ItemStack.of(itemTag));
            *///?}
        }
    }
    //?}
}

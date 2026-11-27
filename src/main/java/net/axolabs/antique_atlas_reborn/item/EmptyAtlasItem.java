package net.axolabs.antique_atlas_reborn.item;

import net.axolabs.antique_atlas_reborn.data.AtlasIdData;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
/*import net.minecraft.world.InteractionResult;
*///?} else {
import net.minecraft.world.InteractionResultHolder;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EmptyAtlasItem extends Item {

    public EmptyAtlasItem(Properties properties) {
        super(properties);
    }

    //? if >=1.21.2 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            level.playSound(player, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1F, 1F);
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        var atlas = createAtlas(level, sp);
        stack.consume(1, player);
        if (stack.isEmpty()) return InteractionResult.SUCCESS.heldItemTransformedTo(atlas);
        if (!player.getInventory().add(atlas)) dropAtlas(player, atlas);
        return InteractionResult.SUCCESS;
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            level.playSound(player, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1F, 1F);
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.pass(stack);
        var atlas = createAtlas(level, sp);
        //? if >=1.20.5 {
        stack.consume(1, player);
        //?} else {
        /*if (!player.getAbilities().instabuild) stack.shrink(1);
        *///?}
        if (stack.isEmpty()) return InteractionResultHolder.success(atlas);
        if (!player.getInventory().add(atlas)) dropAtlas(player, atlas);
        return InteractionResultHolder.success(stack);
    }
    //?}

    /** Новый атлас со своим id, сразу синхронизированный и отсканированный вокруг игрока. */
    private static ItemStack createAtlas(Level level, ServerPlayer sp) {

        int atlasId = AtlasIdData.next(level);
        var atlas = AtlasItem.of(atlasId);

        var data = AtlasStorage.TILES.getData(atlasId, level);
        data.getWorldData(level.dimension()).setBrowsingPositionTo(sp);
        data.syncToPlayer(atlasId, sp);
        AtlasStorage.SCANNER.scanAll(atlasId, data, sp);
        return atlas;
    }

    private static void dropAtlas(Player player, ItemStack atlas) {
        //? if >=26.3 {
        /*player.drop(atlas, false, net.minecraft.util.Prediction.SERVER_ONLY);
        *///?} else {
        player.drop(atlas, false);
        //?}
    }
}

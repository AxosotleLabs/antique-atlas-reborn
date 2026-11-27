package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import top.theillusivec4.curios.api.CuriosDataProvider;

import java.util.concurrent.CompletableFuture;

public class CuriosProvider extends CuriosDataProvider {

    public CuriosProvider(String modId, PackOutput output, ExistingFileHelper efh, CompletableFuture<HolderLookup.Provider> registries) {
        super(modId, output, efh, registries);
    }

    @Override
    public void generate(HolderLookup.Provider registries, ExistingFileHelper efh) {
        createSlot(AccessoryUtil.ATLAS_SLOT)
                .size(1)
                .order(50)
                .icon(AntiqueAtlasReborn.prefix("slot/atlas"));

        createEntities("players_have_atlas")
                .addPlayer()
                .addSlots(AccessoryUtil.ATLAS_SLOT);
    }
}

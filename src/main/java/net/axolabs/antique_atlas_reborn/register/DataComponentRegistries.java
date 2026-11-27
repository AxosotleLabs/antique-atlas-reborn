package net.axolabs.antique_atlas_reborn.register;

//? if >=1.20.5 {
import com.mojang.serialization.Codec;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;

import java.util.function.UnaryOperator;
//?}

/** Data components атласа (с 1.20.5); в 1.20.1 те же данные лежат в NBT стека — см. AtlasItem. */
public class DataComponentRegistries {
    //? if >=1.20.5 {

    public static final RegistryEntry<DataComponentType<Integer>> ATLAS_COMPONENT = component("atlas_component", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Волшебный атлас (скрещён с волшебной картой Twilight Forest на столе карт): видит все известные структуры TF. */
    public static final RegistryEntry<DataComponentType<Unit>> MAGIC = component("magic", builder -> builder
            .persistent(Unit.CODEC)
            .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));


    private static <T> RegistryEntry<DataComponentType<T>> component(String name, UnaryOperator<DataComponentType.Builder<T>> builder) {
        return Platform.register(Registries.DATA_COMPONENT_TYPE, name, () -> builder.apply(DataComponentType.builder()).build());
    }
    //?}

    public static void register() {
    }
}

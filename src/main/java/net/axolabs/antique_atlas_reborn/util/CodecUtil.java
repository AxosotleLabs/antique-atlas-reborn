package net.axolabs.antique_atlas_reborn.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.4 {
/*import net.minecraft.server.packs.metadata.MetadataSectionType;
*///?} else {
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import org.jetbrains.annotations.NotNull;
//?}

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class CodecUtil {

    private CodecUtil() {
    }

    public static <T> Codec<Set<T>> set(Codec<T> codec) {
        return codec.listOf().xmap(HashSet::new, ArrayList::new);
    }

    public static <T extends Enum<T>> Codec<T> ofEnum(Class<T> enumClass) {
        return Codec.STRING.flatXmap(id -> {
            try {
                return DataResult.success(Enum.valueOf(enumClass, id.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                return DataResult.error(() -> "Unknown type: " + id);
            }
        }, value -> DataResult.success(value.name()));
    }

    /** Своя секция .mcmeta по кодеку: с 1.21.4 — MetadataSectionType, раньше — MetadataSectionSerializer. */
    //? if >=1.21.4 {
    /*public static <T> MetadataSectionType<T> metadataSection(Codec<T> codec, ResourceLocation id) {
        return new MetadataSectionType<>(id.toString(), codec);
    }
    *///?} else {
    public static <T> MetadataSectionSerializer<T> metadataSection(Codec<T> codec, ResourceLocation id) {
        return new CodecResourceMetadataSerializer<>(codec, id);
    }

    public record CodecResourceMetadataSerializer<T>(Codec<T> codec, ResourceLocation id) implements MetadataSectionSerializer<T> {

        @Override
        public @NotNull String getMetadataSectionName() {
            return id.toString();
        }

        @Override
        public @NotNull T fromJson(JsonObject json) {
            //? if >=1.20.5 {
            return codec.parse(JsonOps.INSTANCE, json)
                    .getOrThrow(msg -> new IllegalStateException("Failed to parse " + id + " metadata section: " + msg));
            //?} else {
            /*return codec.parse(JsonOps.INSTANCE, json).getOrThrow(false, msg -> {
                throw new IllegalStateException("Failed to parse " + id + " metadata section: " + msg);
            });
            *///?}
        }
    }
    //?}
}

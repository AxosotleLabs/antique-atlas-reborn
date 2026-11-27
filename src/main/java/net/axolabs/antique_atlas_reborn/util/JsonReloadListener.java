package net.axolabs.antique_atlas_reborn.util;

import com.google.gson.JsonElement;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;

//? if >=1.21.2 {
/*import net.minecraft.resources.FileToIdConverter;
import net.minecraft.util.ExtraCodecs;
*///?} else {
import com.google.gson.Gson;
//?}

/** JSON-файлы ресурсов из каталога как JsonElement: с 1.21.2 загрузчик параметризован кодеком. */
//? if >=1.21.2 {
/*public abstract class JsonReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
*///?} else {
public abstract class JsonReloadListener extends SimpleJsonResourceReloadListener {
//?}

    protected JsonReloadListener(String directory) {
        //? if >=1.21.2 {
        /*super(ExtraCodecs.JSON, FileToIdConverter.json(directory));
        *///?} else {
        super(new Gson(), directory);
        //?}
    }
}

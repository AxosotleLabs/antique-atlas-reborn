package net.axolabs.antique_atlas_reborn.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Перенос старых конфигов ModConfigSpec (antique_atlas_reborn-*.toml): только {@code [секция]} и {@code ключ = значение}. */
final class TomlImport {
    private static final String[] SUFFIXES = {"common", "local", "server", "client"};


    private TomlImport() {
    }

    static JsonObject read(Path configDir) {
        var root = new JsonObject();
        for (var suffix : SUFFIXES) {
            var file = configDir.resolve(AntiqueAtlasReborn.MODID + "-" + suffix + ".toml");
            if (!Files.isRegularFile(file)) continue;
            try {
                parse(Files.readAllLines(file, StandardCharsets.UTF_8), root);
            } catch (IOException e) {
                AntiqueAtlasReborn.LOGGER.warn("Cannot read old config {}: {}", file, e.toString());
            }
        }
        return root;
    }

    private static void parse(Iterable<String> lines, JsonObject root) {
        JsonObject section = null;
        for (var raw : lines) {
            var line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[")) {
                var name = line.substring(1, Math.max(1, line.indexOf(']'))).trim();
                name = name.substring(name.lastIndexOf('.') + 1);
                if (!root.has(name)) root.add(name, new JsonObject());
                section = root.getAsJsonObject(name);
                continue;
            }
            var eq = line.indexOf('=');
            if (section == null || eq <= 0) continue;
            var key = line.substring(0, eq).trim();
            var value = line.substring(eq + 1).trim();
            if (value.startsWith("\"")) {
                var end = value.indexOf('"', 1);
                value = end > 0 ? value.substring(1, end) : value.substring(1);
            } else if (value.contains("#")) {
                value = value.substring(0, value.indexOf('#')).trim();
            }
            section.add(key, new JsonPrimitive(value));
        }
    }
}

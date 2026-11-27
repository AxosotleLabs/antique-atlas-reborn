package net.axolabs.antique_atlas_reborn.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Опция config/antique_atlas_reborn.json: {@code "<section>": {"<key>": значение}}.
 * Подпись и подсказка в экране — {@code antique_atlas_reborn.configuration.<key>[.tooltip]}.
 */
public abstract class ConfigOption<T> implements Supplier<T> {
    private final String section;
    private final String key;
    private final T defaultValue;
    private volatile T value;


    protected ConfigOption(String section, String key, T defaultValue) {
        this.section = section;
        this.key = key;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    @Override
    public T get() {
        AtlasConfig.refresh();
        return value;
    }

    public T getDefault() {
        return defaultValue;
    }

    /** Значение вне диапазона прижимается к границе; на диск — {@link #save()}. */
    public void set(T value) {
        this.value = clamp(value);
    }

    public void save() {
        AtlasConfig.save();
    }

    public String section() { return section; }

    public String key() { return key; }

    public boolean isValid(T value) {
        return clamp(value).equals(value);
    }

    protected T clamp(T value) {
        return value;
    }

    /** Значение из json или null, если тип не тот. */
    protected abstract @Nullable T read(JsonElement json);

    protected abstract JsonElement write(T value);

    /** @return false, если значения не было или его пришлось исправить */
    boolean load(@Nullable JsonElement json) {
        var read = json == null ? null : read(json);
        if (read == null) {
            value = defaultValue;
            return false;
        }
        value = clamp(read);
        return value.equals(read);
    }

    JsonElement write() {
        return write(value);
    }

    public static final class BoolOption extends ConfigOption<Boolean> {

        BoolOption(String section, String key, boolean defaultValue) {
            super(section, key, defaultValue);
        }

        @Override
        protected @Nullable Boolean read(JsonElement json) {
            if (!(json instanceof JsonPrimitive p)) return null;
            if (p.isBoolean()) return p.getAsBoolean();
            var s = p.getAsString().trim();
            return s.equalsIgnoreCase("true") ? Boolean.TRUE : s.equalsIgnoreCase("false") ? Boolean.FALSE : null;
        }

        @Override
        protected JsonElement write(Boolean value) {
            return new JsonPrimitive(value);
        }
    }

    public static final class IntOption extends ConfigOption<Integer> {
        private final int min, max;

        IntOption(String section, String key, int defaultValue, int min, int max) {
            super(section, key, defaultValue);
            this.min = min;
            this.max = max;
        }

        public int min() { return min; }

        public int max() { return max; }

        @Override
        protected Integer clamp(Integer value) {
            return Math.max(min, Math.min(max, value));
        }

        @Override
        protected @Nullable Integer read(JsonElement json) {
            if (!(json instanceof JsonPrimitive p)) return null;
            try {
                return (int) Math.round(Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Double.parseDouble(p.getAsString().trim()))));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        protected JsonElement write(Integer value) {
            return new JsonPrimitive(value);
        }
    }

    public static final class DoubleOption extends ConfigOption<Double> {
        private final double min, max;

        DoubleOption(String section, String key, double defaultValue, double min, double max) {
            super(section, key, defaultValue);
            this.min = min;
            this.max = max;
        }

        public double min() { return min; }

        public double max() { return max; }

        @Override
        protected Double clamp(Double value) {
            return Double.isNaN(value) ? getDefault() : Math.max(min, Math.min(max, value));
        }

        @Override
        protected @Nullable Double read(JsonElement json) {
            if (!(json instanceof JsonPrimitive p)) return null;
            try {
                return Double.parseDouble(p.getAsString().trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        protected JsonElement write(Double value) {
            return new JsonPrimitive(value);
        }
    }

    public static final class EnumOption<E extends Enum<E>> extends ConfigOption<E> {
        private final E[] values;

        EnumOption(String section, String key, E defaultValue) {
            super(section, key, defaultValue);
            this.values = defaultValue.getDeclaringClass().getEnumConstants();
        }

        public E[] values() { return values; }

        @Override
        protected @Nullable E read(JsonElement json) {
            if (!(json instanceof JsonPrimitive p)) return null;
            var name = p.getAsString().trim();
            for (var e : values) {
                if (e.name().equalsIgnoreCase(name)) return e;
            }
            return null;
        }

        @Override
        protected JsonElement write(E value) {
            return new JsonPrimitive(value.name().toLowerCase(Locale.ROOT));
        }
    }
}

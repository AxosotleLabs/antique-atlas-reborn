package net.axolabs.antique_atlas_reborn.ui.screen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.config.ConfigOption;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
//? if <1.21 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Настройки мода (config/antique_atlas_reborn.json), строятся по {@link AtlasConfig#options()}.
 * Подписи — {@code antique_atlas_reborn.configuration.<ключ>}, подсказки — {@code .tooltip}, секции — по имени секции.
 * Только простые виджеты (без списков) — один класс на все версии; не влезло — следующая страница.
 */
public class AtlasConfigScreen extends Screen {
    private static final String PREFIX = AntiqueAtlasReborn.MODID + ".configuration.";
    private static final int ROW = 24;
    private static final int ROW_WIDTH = 360;
    private static final int RESET_WIDTH = 50;
    private static final int WIDGET_WIDTH = 120;
    private static final int TOP = 30;
    private static final int MAX_SLIDER_STEPS = 256;
    private static final int VALID = 0xFFE0E0E0;
    private static final int INVALID = 0xFFFF5555;
    private static final int HEADER = 0xFFE08A;

    private final Screen parent;
    private final Map<ConfigOption<?>, Object> pending = new LinkedHashMap<>();
    // текст полей ввода, который пока не разбирается или вне диапазона
    private final Map<ConfigOption<?>, String> drafts = new HashMap<>();
    private final Map<ConfigOption<?>, Button> resets = new HashMap<>();
    private int page;
    private Button done;


    public AtlasConfigScreen(Screen parent) {
        super(Component.translatable(PREFIX + "title"));
        this.parent = parent;
        AtlasConfig.refresh();
        for (var option : AtlasConfig.options()) {
            pending.put(option, option.get());
        }
    }

    @Override
    protected void init() {
        resets.clear();
        var pages = paginate(Math.max(4, (height - TOP - 36) / ROW));
        page = Math.min(page, pages.size() - 1);
        var left = (width - ROW_WIDTH) / 2;

        var title = pages.size() > 1
                ? this.title.copy().append(" (" + (page + 1) + "/" + pages.size() + ")")
                : this.title;
        addRenderableWidget(new StringWidget((width - font.width(title)) / 2, 10, font.width(title), 9, title, font));

        var y = TOP;
        for (var row : pages.get(page)) {
            if (row instanceof String section) {
                var label = name(section).copy().withStyle(s -> s.withBold(true).withColor(HEADER));
                var header = addRenderableWidget(new StringWidget((width - font.width(label)) / 2, y + 8, font.width(label), 9, label, font));
                var tooltip = tooltip(section);
                if (tooltip != null) header.setTooltip(Tooltip.create(tooltip));
            } else if (row instanceof ConfigOption<?> option) {
                addRow(option, left, y);
            }
            y += ROW;
        }

        var bottom = height - 28;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(width / 2 - 126, bottom, 20, 20).build()).active = page > 0;
        done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(width / 2 - 100, bottom, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(width / 2 + 106, bottom, 20, 20).build()).active = page < pages.size() - 1;
        validate();
    }

    //? if <1.21 {
    /*@Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}

    @Override
    public void onClose() {
        if (done == null || done.active) save();
        minecraft.setScreen(parent);
    }

    // строки страниц: String — заголовок секции, ConfigOption — опция; секция, перешедшая на новую страницу, повторяет заголовок
    private List<List<Object>> paginate(int rowsPerPage) {
        var pages = new ArrayList<List<Object>>();
        var current = new ArrayList<Object>();
        String section = null;
        for (var option : AtlasConfig.options()) {
            var newSection = !option.section().equals(section);
            if (current.size() + (newSection ? 2 : 1) > rowsPerPage) {
                pages.add(current);
                current = new ArrayList<>();
            }
            if (newSection || current.isEmpty()) current.add(option.section());
            section = option.section();
            current.add(option);
        }
        if (!current.isEmpty()) pages.add(current);
        return pages;
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addRow(ConfigOption<?> option, int left, int y) {
        var label = name(option.key());
        var tooltip = tooltip(option.key());
        var labelWidget = addRenderableWidget(new StringWidget(left, y + 6, Math.min(font.width(label), ROW_WIDTH - WIDGET_WIDTH - RESET_WIDTH - 8), 9, label, font));
        var x = left + ROW_WIDTH - WIDGET_WIDTH - RESET_WIDTH - 4;

        AbstractWidget widget;
        if (option instanceof ConfigOption.BoolOption bool) {
            widget = CycleButton.onOffBuilder((Boolean) pending.get(bool)).displayOnlyValue()
                    .create(x, y, WIDGET_WIDTH, 20, label, (b, v) -> change(bool, v));
        } else if (option instanceof ConfigOption.EnumOption choice) {
            widget = enumButton(choice, label, x, y);
        } else if (option instanceof ConfigOption.IntOption range && (long) range.max() - range.min() <= MAX_SLIDER_STEPS) {
            widget = new Slider(x, y,
                    () -> ((Integer) pending.get(range) - range.min()) / (double) Math.max(1, range.max() - range.min()),
                    v -> change(range, range.min() + (int) Math.round(v * (range.max() - range.min()))),
                    () -> Component.literal(String.valueOf(pending.get(range))));
        } else if (option instanceof ConfigOption.DoubleOption range && range.max() - range.min() <= 1.0) {
            widget = new Slider(x, y,
                    () -> ((Double) pending.get(range) - range.min()) / Math.max(1e-9, range.max() - range.min()),
                    v -> change(range, Math.round((range.min() + v * (range.max() - range.min())) * 100) / 100.0),
                    () -> Component.literal(String.format(Locale.ROOT, "%.2f", (Double) pending.get(range))));
        } else if (option instanceof ConfigOption.IntOption range) {
            widget = textBox(range, label, x, y, Integer::parseInt);
        } else if (option instanceof ConfigOption.DoubleOption range) {
            widget = textBox(range, label, x, y, Double::parseDouble);
        } else {
            return;
        }
        addRenderableWidget(widget);
        if (tooltip != null) {
            widget.setTooltip(Tooltip.create(tooltip));
            labelWidget.setTooltip(Tooltip.create(tooltip));
        }

        var reset = addRenderableWidget(Button.builder(Component.translatable("controls.reset"), b -> {
                    drafts.remove(option);
                    pending.put(option, option.getDefault());
                    rebuildWidgets();
                })
                .bounds(left + ROW_WIDTH - RESET_WIDTH, y, RESET_WIDTH, 20)
                .build());
        resets.put(option, reset);
    }

    private <E extends Enum<E>> CycleButton<E> enumButton(ConfigOption.EnumOption<E> option, Component label, int x, int y) {
        @SuppressWarnings("unchecked")
        var value = (E) pending.get(option);
        //? if >=1.21.11 {
        /*return CycleButton.<E>builder(e -> enumName(option, e), value)
                .withValues(option.values())
        *///?} else {
        return CycleButton.<E>builder(e -> enumName(option, e))
                .withValues(option.values())
                .withInitialValue(value)
        //?}
                .displayOnlyValue()
                .create(x, y, WIDGET_WIDTH, 20, label, (b, v) -> change(option, v));
    }

    private <T> EditBox textBox(ConfigOption<T> option, Component label, int x, int y, Function<String, T> parser) {
        var box = new EditBox(font, x, y, WIDGET_WIDTH, 20, label);
        box.setMaxLength(32);
        box.setValue(drafts.getOrDefault(option, String.valueOf(pending.get(option))));
        box.setTextColor(drafts.containsKey(option) ? INVALID : VALID);
        box.setResponder(text -> {
            T value = null;
            try {
                value = parser.apply(text.trim());
            } catch (RuntimeException ignored) {
            }
            if (value != null && option.isValid(value)) {
                drafts.remove(option);
                pending.put(option, value);
                box.setTextColor(VALID);
            } else {
                drafts.put(option, text);
                box.setTextColor(INVALID);
            }
            validate();
        });
        return box;
    }

    private void change(ConfigOption<?> option, Object value) {
        pending.put(option, value);
        validate();
    }

    private void validate() {
        resets.forEach((option, reset) -> reset.active = drafts.containsKey(option) || !option.getDefault().equals(pending.get(option)));
        if (done != null) done.active = drafts.isEmpty();
    }

    @SuppressWarnings("unchecked")
    private void save() {
        pending.forEach((option, value) -> ((ConfigOption<Object>) option).set(value));
        AtlasConfig.save();
    }

    private static Component name(String key) {
        return Language.getInstance().has(PREFIX + key) ? Component.translatable(PREFIX + key) : Component.literal(key);
    }

    private static @Nullable Component tooltip(String key) {
        return Language.getInstance().has(PREFIX + key + ".tooltip") ? Component.translatable(PREFIX + key + ".tooltip") : null;
    }

    private static Component enumName(ConfigOption<?> option, Enum<?> value) {
        var key = option.key() + "." + value.name().toLowerCase(Locale.ROOT);
        return Language.getInstance().has(PREFIX + key) ? Component.translatable(PREFIX + key) : Component.literal(value.name());
    }

    private static class Slider extends AbstractSliderButton {
        private final DoubleConsumer setter;
        private final Supplier<Component> text;

        Slider(int x, int y, DoubleSupplier getter, DoubleConsumer setter, Supplier<Component> text) {
            super(x, y, WIDGET_WIDTH, 20, Component.empty(), getter.getAsDouble());
            this.setter = setter;
            this.text = text;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (text != null) setMessage(text.get());
        }

        @Override
        protected void applyValue() {
            setter.accept(value);
        }
    }
}

package net.axolabs.antique_atlas_reborn.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.client.AtlasClientAPI;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.gui.base.GuiComponent;
import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.network.c2s.PutMarkerC2SPacket;
import net.axolabs.antique_atlas_reborn.register.MarkerRegistries;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Окно создания метки в стиле атласа: пергамент, чернила, кляксы краски.
 */
public class GuiMarkerFinalizer extends GuiComponent {
    private static final ResourceLocation PANEL = tex("panel");
    private static final ResourceLocation SLOT = tex("slot");
    private static final ResourceLocation BLOT = tex("blot");
    private static final ResourceLocation BLOT_RING = tex("blot_ring");
    private static final ResourceLocation BUTTON = tex("button");

    private static final int INK = 0xFF4C1A0B;
    private static final int INK_SOFT = 0xFF75321E;
    private static final int INK_FADED = 0xFF96643C;

    private static final int PANEL_WIDTH = 208;
    private static final int PANEL_HEIGHT = 176;

    private static final int FIELD_X = 22;
    private static final int FIELD_Y = 30;
    private static final int FIELD_WIDTH = PANEL_WIDTH - FIELD_X * 2;

    private static final int SLOT_SIZE = 26;
    private static final int SLOT_GAP = 2;
    private static final int SLOT_COLUMNS = 6;
    private static final int SLOT_ROWS = 2;
    private static final int SLOTS_Y = 48;
    private static final int ICON_SIZE = 22;

    private static final int BLOT_SIZE = 14;
    private static final int RING_SIZE = 16;
    private static final int BLOT_CELL = 16;
    private static final int BLOT_GAP = 2;
    private static final int BLOT_COLUMNS = 8;
    private static final int BLOTS_Y = 110;

    private static final int BUTTON_WIDTH = 68;
    private static final int BUTTON_HEIGHT = 16;
    private static final int BUTTONS_Y = 150;
    private static final int BUTTON_GAP = 16;

    private static final Component TITLE = Component.translatable("gui.antique_atlas_reborn.marker.title");
    private static final Component PLACEHOLDER = Component.translatable("gui.antique_atlas_reborn.marker.label");
    private static final Component DONE = Component.translatable("gui.done");
    private static final Component CANCEL = Component.translatable("gui.cancel");

    private static final DyeColor[] DYES = DyeColor.values();

    private final Consumer<GuiMarkerFinalizer> onSelectionChanged;
    private final List<MarkerType> types = new ArrayList<>();

    private @Nullable Level level;
    private int atlasId;
    private int markerX;
    private int markerZ;
    private int anchorScreenX = -1;
    private String label = "";
    private int typeRowOffset;
    private int ticks;

    private MarkerType selectedType = MarkerRegistries.RED_X_SMALL.get();
    private int selectedColor = ColorUtil.dye(DyeColor.WHITE);

    private int panelX;
    private int panelY;


    public GuiMarkerFinalizer(Consumer<GuiMarkerFinalizer> onSelectionChanged) {
        this.onSelectionChanged = onSelectionChanged;
    }

    public void setMarkerData(Level level, int atlasId, int markerX, int markerZ) {
        this.level = level;
        this.atlasId = atlasId;
        this.markerX = markerX;
        this.markerZ = markerZ;
        this.label = "";
        this.typeRowOffset = 0;
    }

    /** X точки клика на экране — окно встаёт в другую половину, чтобы не закрывать метку. */
    public void setAnchorScreenX(int screenX) {
        this.anchorScreenX = screenX;
    }

    public MarkerType getSelectedType() { return selectedType; }
    public int getSelectedColor() { return selectedColor; }

    public void clearLevel() {
        level = null;
    }

    @Override
    protected void init() {
        super.init();
        types.clear();
        for (var type : MarkerRegistries.MARKER_REGISTRY) {
            if (!type.isTechnical()) types.add(type);
        }
        if (!types.contains(selectedType) && !types.isEmpty()) selectedType = types.get(0);

        var half = width / 2;
        var centerX = anchorScreenX < 0 ? half : anchorScreenX < half ? half + half / 2 : half / 2;
        panelX = Mth.clamp(centerX - PANEL_WIDTH / 2, 4, Math.max(4, width - PANEL_WIDTH - 4));
        panelY = (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x40000000);
        GuiRender.enableBlend();
        GuiRender.color(1, 1, 1, 1);
        GuiRender.blit(graphics, PANEL, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);

        var title = TITLE;
        graphics.drawString(font, title, panelX + (PANEL_WIDTH - font.width(title)) / 2, panelY + 14, INK, false);

        renderField(graphics);
        renderTypes(graphics, mouseX, mouseY);
        renderColors(graphics, mouseX, mouseY);
        renderButton(graphics, DONE, buttonX(true), mouseX, mouseY);
        renderButton(graphics, CANCEL, buttonX(false), mouseX, mouseY);

        GuiRender.color(1, 1, 1, 1);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderField(GuiGraphics graphics) {
        var x = panelX + FIELD_X;
        var y = panelY + FIELD_Y;
        if (label.isEmpty()) {
            graphics.drawString(font, PLACEHOLDER, x + 2, y, INK_FADED, false);
        } else {
            var visible = font.plainSubstrByWidth(label, FIELD_WIDTH - 6, true);
            graphics.drawString(font, visible, x + 2, y, INK, false);
        }
        if (ticks / 6 % 2 == 0) {
            var caretX = x + 2 + Math.min(font.width(label), FIELD_WIDTH - 6);
            graphics.fill(caretX, y - 1, caretX + 1, y + 9, INK);
        }
        for (int i = 0; i < FIELD_WIDTH; i += 2) {
            graphics.fill(x + i, y + 10, x + i + 1, y + 11, INK_SOFT);
        }
    }

    private void renderTypes(GuiGraphics graphics, int mouseX, int mouseY) {
        var first = typeRowOffset * SLOT_COLUMNS;
        var last = Math.min(types.size(), first + SLOT_COLUMNS * SLOT_ROWS);
        for (int i = first; i < last; i++) {
            var type = types.get(i);
            var x = slotX(i - first);
            var y = slotY(i - first);
            var selected = type == selectedType;
            var hover = inside(mouseX, mouseY, x, y, SLOT_SIZE, SLOT_SIZE);
            var state = selected ? 2 : hover ? 1 : 0;
            GuiRender.color(1, 1, 1, 1);
            GuiRender.blit(graphics, SLOT, x, y, SLOT_SIZE, SLOT_SIZE, 0, state * SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE * 3);

            var ix = x + (SLOT_SIZE - ICON_SIZE) / 2;
            var iy = y + (SLOT_SIZE - ICON_SIZE) / 2;
            var icon = type.getTexture();
            if (icon != null) icon.draw(graphics, ix, iy, ICON_SIZE, ICON_SIZE);
            var accent = type.getTextureAccent();
            if (accent != null) {
                setTint(selectedColor);
                accent.draw(graphics, ix, iy, ICON_SIZE, ICON_SIZE);
            }
        }
        GuiRender.color(1, 1, 1, 1);

        var rows = typeRowCount();
        if (rows > SLOT_ROWS) {
            var hintY = panelY + SLOTS_Y + SLOT_ROWS * (SLOT_SIZE + SLOT_GAP) - 1;
            var text = (typeRowOffset + 1) + "/" + (rows - SLOT_ROWS + 1);
            graphics.drawString(font, text, panelX + PANEL_WIDTH - 22 - font.width(text), hintY, INK_FADED, false);
        }
    }

    private void renderColors(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < DYES.length; i++) {
            var color = ColorUtil.dye(DYES[i]);
            var x = blotX(i);
            var y = blotY(i);
            var hover = inside(mouseX, mouseY, x, y, BLOT_CELL, BLOT_CELL);
            var offset = hover ? -1 : 0;
            setTint(color);
            GuiRender.blit(graphics, BLOT, x + 1, y + 1 + offset, BLOT_SIZE, BLOT_SIZE, 0, 0, BLOT_SIZE, BLOT_SIZE, BLOT_SIZE, BLOT_SIZE);
            GuiRender.color(1, 1, 1, 1);
            if (color == selectedColor) {
                GuiRender.blit(graphics, BLOT_RING, x, y + offset, RING_SIZE, RING_SIZE, 0, 0, RING_SIZE, RING_SIZE, RING_SIZE, RING_SIZE);
            }
        }
    }

    private void renderButton(GuiGraphics graphics, Component text, int x, int mouseX, int mouseY) {
        var y = panelY + BUTTONS_Y;
        var hover = inside(mouseX, mouseY, x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        GuiRender.color(1, 1, 1, 1);
        GuiRender.blit(graphics, BUTTON, x, y, BUTTON_WIDTH, BUTTON_HEIGHT, 0, hover ? BUTTON_HEIGHT : 0, BUTTON_WIDTH, BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT * 2);
        graphics.drawString(font, text, x + (BUTTON_WIDTH - font.width(text)) / 2, y + 4, hover ? INK : INK_SOFT, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return true;

        if (inside(mx, my, buttonX(true), panelY + BUTTONS_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            click();
            confirm();
            return true;
        }
        if (inside(mx, my, buttonX(false), panelY + BUTTONS_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            click();
            closeChild();
            return true;
        }

        var first = typeRowOffset * SLOT_COLUMNS;
        var last = Math.min(types.size(), first + SLOT_COLUMNS * SLOT_ROWS);
        for (int i = first; i < last; i++) {
            if (!inside(mx, my, slotX(i - first), slotY(i - first), SLOT_SIZE, SLOT_SIZE)) continue;
            selectedType = types.get(i);
            click();
            onSelectionChanged.accept(this);
            return true;
        }

        for (int i = 0; i < DYES.length; i++) {
            if (!inside(mx, my, blotX(i), blotY(i), BLOT_CELL, BLOT_CELL)) continue;
            selectedColor = ColorUtil.dye(DYES[i]);
            click();
            onSelectionChanged.accept(this);
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        var maxOffset = Math.max(0, typeRowCount() - SLOT_ROWS);
        if (maxOffset > 0 && dy != 0) typeRowOffset = Mth.clamp(typeRowOffset + (dy > 0 ? -1 : 1), 0, maxOffset);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case InputConstants.KEY_ESCAPE -> closeChild();
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> confirm();
            case InputConstants.KEY_BACKSPACE -> {
                if (label.isEmpty()) break;
                label = isControlDown() || isAltDown()
                        ? label.substring(0, Math.max(0, label.stripTrailing().lastIndexOf(' ') + 1))
                        : label.substring(0, label.offsetByCodePoints(label.length(), -1));
            }
            default -> {
                if (isPaste(key, modifiers)) insert(minecraft.keyboardHandler.getClipboard());
                if (isCopy(key, modifiers)) minecraft.keyboardHandler.setClipboard(label);
                if (isCut(key, modifiers)) {
                    minecraft.keyboardHandler.setClipboard(label);
                    label = "";
                }
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        //? if >=1.20.5 {
        if (StringUtil.isAllowedChatCharacter(c)) insert(Character.toString(c));
        //?} else {
        /*if (net.minecraft.SharedConstants.isAllowedChatCharacter(c)) insert(Character.toString(c));
        *///?}
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    private void insert(String text) {
        //? if >=1.20.5 {
        var filtered = StringUtil.filterText(text);
        //?} else {
        /*var filtered = net.minecraft.SharedConstants.filterText(text);
        *///?}
        var room = PutMarkerC2SPacket.MAX_LABEL_LENGTH - label.length();
        if (room <= 0 || filtered.isEmpty()) return;
        label += filtered.length() > room ? filtered.substring(0, room) : filtered;
    }

    private void confirm() {
        var player = Minecraft.getInstance().player;
        if (level != null) {
            AtlasClientAPI.getMarkerAPI().putMarker(level, true, atlasId, selectedType.getId(),
                    Component.literal(label.strip()), markerX, markerZ, selectedColor);
            if (player != null) {
                level.playSound(player, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER,
                        SoundSource.AMBIENT, 1F, 1F);
            }
        }
        closeChild();
    }

    private int typeRowCount() {
        return (types.size() + SLOT_COLUMNS - 1) / SLOT_COLUMNS;
    }

    private int slotX(int index) {
        var rowWidth = SLOT_COLUMNS * SLOT_SIZE + (SLOT_COLUMNS - 1) * SLOT_GAP;
        return panelX + (PANEL_WIDTH - rowWidth) / 2 + index % SLOT_COLUMNS * (SLOT_SIZE + SLOT_GAP);
    }

    private int slotY(int index) {
        return panelY + SLOTS_Y + index / SLOT_COLUMNS * (SLOT_SIZE + SLOT_GAP);
    }

    private int blotX(int index) {
        var rowWidth = BLOT_COLUMNS * BLOT_CELL + (BLOT_COLUMNS - 1) * BLOT_GAP;
        return panelX + (PANEL_WIDTH - rowWidth) / 2 + index % BLOT_COLUMNS * (BLOT_CELL + BLOT_GAP);
    }

    private int blotY(int index) {
        return panelY + BLOTS_Y + index / BLOT_COLUMNS * (BLOT_CELL + BLOT_GAP);
    }

    private int buttonX(boolean done) {
        var total = BUTTON_WIDTH * 2 + BUTTON_GAP;
        var left = panelX + (PANEL_WIDTH - total) / 2;
        return done ? left : left + BUTTON_WIDTH + BUTTON_GAP;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void setTint(int rgb) {
        GuiRender.color(ColorUtil.red(rgb) / 255f, ColorUtil.green(rgb) / 255f,
                ColorUtil.blue(rgb) / 255f, 1);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.6F, 0.6F));
    }

    private static ResourceLocation tex(String name) {
        return AntiqueAtlasReborn.prefix("textures/gui/marker/" + name + ".png");
    }
}

package net.axolabs.antique_atlas_reborn.gui.base;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
/*import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
*///?}
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Дерево GUI-компонентов. Все координаты — абсолютные GUI-координаты (как у ванильного Screen),
 * поэтому от GUI scale и Retina/HiDPI ничего не зависит.
 */
public class GuiComponent extends Screen {
    private final List<GuiComponent> children = new CopyOnWriteArrayList<>();
    private @Nullable GuiComponent parent;
    private @Nullable Component tooltip;

    protected int properWidth;
    protected int properHeight;
    protected int contentWidth;
    protected int contentHeight;
    protected boolean hovered;

    private boolean sizeIsInvalid;
    private boolean clipped;
    private int guiX;
    private int guiY;


    public GuiComponent() {
        super(Component.empty());
    }

    public void setGuiCoords(int x, int y) {
        var dx = x - guiX;
        var dy = y - guiY;
        if (dx == 0 && dy == 0) return;
        guiX = x;
        guiY = y;
        for (int i = 0; i < children.size(); i++) {
            children.get(i).offsetGuiCoords(dx, dy);
        }
        if (parent != null) parent.invalidateSize();
    }

    public final void setRelativeCoords(int x, int y) {
        if (parent == null) {
            setGuiCoords(x, y);
        } else {
            setGuiCoords(parent.guiX + x, parent.guiY + y);
        }
    }

    public final void setRelativeX(int x) {
        setGuiCoords(parent == null ? x : parent.guiX + x, guiY);
    }

    public final void setRelativeY(int y) {
        setGuiCoords(guiX, parent == null ? y : parent.guiY + y);
    }

    public final void offsetGuiCoords(int dx, int dy) {
        setGuiCoords(guiX + dx, guiY + dy);
    }

    public int getGuiX() { return guiX; }
    public int getGuiY() { return guiY; }
    public int getRelativeX() { return parent == null ? guiX : guiX - parent.guiX; }
    public int getRelativeY() { return parent == null ? guiY : guiY - parent.guiY; }

    public int getWidth() { return contentWidth; }
    public int getHeight() { return contentHeight; }

    public void setSize(int width, int height) {
        properWidth = width;
        properHeight = height;
        contentWidth = width;
        contentHeight = height;
        invalidateSize();
    }

    public <T extends GuiComponent> T addChild(T child) {
        doAddChild(child, null);
        return child;
    }

    public <T extends GuiComponent> T addChildBehind(GuiComponent behind, T child) {
        doAddChild(child, behind);
        return child;
    }

    private void doAddChild(GuiComponent child, @Nullable GuiComponent behind) {
        if (child == this || child == parent || children.contains(child)) return;
        var i = behind == null ? -1 : children.indexOf(behind);
        if (i == -1) {
            children.add(child);
        } else {
            children.add(i, child);
        }
        child.parent = this;
        child.setGuiCoords(guiX, guiY);
        initChild(child);
        invalidateSize();
    }

    public void removeChild(@Nullable GuiComponent child) {
        if (child == null || !children.remove(child)) return;
        child.parent = null;
        invalidateSize();
        onChildClosed(child);
    }

    public void removeAllChildren() {
        for (int i = 0; i < children.size(); i++) {
            children.get(i).parent = null;
        }
        children.clear();
        invalidateSize();
    }

    public @Nullable GuiComponent getParent() { return parent; }
    public List<GuiComponent> getChildren() { return children; }

    /** Убирает компонент из родителя; у корневого — закрывает экран. */
    public void closeChild() {
        if (parent != null) {
            parent.removeChild(this);
        } else {
            Minecraft.getInstance().setScreen(null);
        }
    }

    protected void onChildClosed(GuiComponent child) {
    }

    public void setClipped(boolean value) {
        clipped = value;
    }

    public boolean isClipped() {
        return clipped;
    }

    public boolean contains(double mx, double my) {
        return mx >= guiX && mx < guiX + getWidth() && my >= guiY && my < guiY + getHeight();
    }

    protected boolean allowChildHover(double mx, double my) {
        return true;
    }

    private void updateHover(double mx, double my, boolean allowed) {
        hovered = allowed && !clipped && contains(mx, my);
        var childAllowed = allowed && allowChildHover(mx, my);
        for (int i = 0; i < children.size(); i++) {
            children.get(i).updateHover(mx, my, childAllowed);
        }
    }

    private void updateRootHover(double mx, double my) {
        if (parent == null) updateHover(mx, my, true);
    }

    protected void drawTooltip(Component text) {
        var root = this;
        while (root.parent != null) root = root.parent;
        root.tooltip = text;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        updateRootHover(mx, my);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).mouseClicked(mx, my, button)) return true;
        }
        return superMouseClicked(mx, my, button);
    }

    public boolean mouseReleased(double mx, double my, int button) {
        updateRootHover(mx, my);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).mouseReleased(mx, my, button)) return true;
        }
        return superMouseReleased(mx, my, button);
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        updateRootHover(mx, my);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).mouseDragged(mx, my, button, dx, dy)) return true;
        }
        return superMouseDragged(mx, my, button, dx, dy);
    }

    // до 1.20.2 у прокрутки одна дельта (вертикальная) — переводим в два аргумента
    //? if <1.20.2 {
    /*@Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        return mouseScrolled(mx, my, 0, delta);
    }
    *///?}

    //? if >=1.20.2 {
    @Override
    //?}
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        updateRootHover(mx, my);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).mouseScrolled(mx, my, dx, dy)) return true;
        }
        //? if >=1.20.2 {
        return super.mouseScrolled(mx, my, dx, dy);
        //?} else {
        /*return super.mouseScrolled(mx, my, dy);
        *///?}
    }

    @Override
    public void mouseMoved(double mx, double my) {
        updateRootHover(mx, my);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).keyPressed(key, scan, modifiers)) return true;
        }
        return superKeyPressed(key, scan, modifiers);
    }

    public boolean keyReleased(int key, int scan, int modifiers) {
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).keyReleased(key, scan, modifiers)) return true;
        }
        return superKeyReleased(key, scan, modifiers);
    }

    public boolean charTyped(char c, int modifiers) {
        for (int i = children.size() - 1; i >= 0; i--) {
            if (i < children.size() && children.get(i).charTyped(c, modifiers)) return true;
        }
        return superCharTyped(c, modifiers);
    }

    // с 26.1 Screen «извлекает» состояние кадра (extractRenderState) — внутри GUI атласа метод по-прежнему render
    //? if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
    *///?}

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateRootHover(mouseX, mouseY);
        //? if >=26.1 {
        /*super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        *///?} else {
        super.render(graphics, mouseX, mouseY, partialTick);
        //?}
        for (int i = 0; i < children.size(); i++) {
            var child = children.get(i);
            if (!child.clipped) child.render(graphics, mouseX, mouseY, partialTick);
        }
        if (parent == null && tooltip != null) {
            //? if >=1.21.6 {
            /*graphics.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
            *///?} else {
            graphics.renderTooltip(font, tooltip, mouseX, mouseY);
            //?}
            tooltip = null;
        }
    }

    //? if >=1.20.2 && <26.1 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
    //?} elif <1.20.2 {
    /*@Override
    public void renderBackground(GuiGraphics graphics) {
    }
    *///?}

    @Override
    public void tick() {
        for (int i = 0; i < children.size(); i++) {
            children.get(i).tick();
        }
        super.tick();
        if (sizeIsInvalid) validateSize();
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < children.size(); i++) {
            initChild(children.get(i));
        }
    }

    @Override
    public void onClose() {
        if (parent != null) {
            closeChild();
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return parent == null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void initChild(GuiComponent child) {
        //? if >=1.21.9 {
        /*child.init(width, height);
        *///?} else {
        child.init(Minecraft.getInstance(), width, height);
        //?}
    }

    // ---- ввод: внутри GUI атласа события старого вида (x, y, кнопка / клавиша, скан-код, модификаторы),
    // с 1.21.9 Screen получает record-события — переводим их здесь

    //? if >=1.21.9 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return mouseClicked(event.x(), event.y(), legacyButton(event.button()));
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return mouseReleased(event.x(), event.y(), legacyButton(event.button()));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return mouseDragged(event.x(), event.y(), legacyButton(event.button()), dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return keyPressed(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        return keyReleased(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        //? if >=26.1 {
        /^return Character.isBmpCodePoint(event.codepoint()) && charTyped((char) event.codepoint(), 0);
        ^///?} else {
        return Character.isBmpCodePoint(event.codepoint()) && charTyped((char) event.codepoint(), event.modifiers());
        //?}
    }

    // внутри GUI атласа кнопки мыши в нумерации GLFW (0 — левая, 1 — правая, 2 — средняя);
    // 26.3 перешёл на SDL: 1 — левая, 2 — средняя, 3 — правая
    private static int legacyButton(int button) {
        //? if >=26.3 {
        /^return switch (button) {
            case 1 -> 0;
            case 2 -> 2;
            case 3 -> 1;
            default -> button - 1;
        };
        ^///?} else {
        return button;
        //?}
    }

    private static int nativeButton(int button) {
        //? if >=26.3 {
        /^return switch (button) {
            case 0 -> 1;
            case 1 -> 3;
            case 2 -> 2;
            default -> button + 1;
        };
        ^///?} else {
        return button;
        //?}
    }

    private boolean superMouseClicked(double mx, double my, int button) {
        return super.mouseClicked(new MouseButtonEvent(mx, my, new MouseButtonInfo(nativeButton(button), 0)), false);
    }

    private boolean superMouseReleased(double mx, double my, int button) {
        return super.mouseReleased(new MouseButtonEvent(mx, my, new MouseButtonInfo(nativeButton(button), 0)));
    }

    private boolean superMouseDragged(double mx, double my, int button, double dx, double dy) {
        return super.mouseDragged(new MouseButtonEvent(mx, my, new MouseButtonInfo(nativeButton(button), 0)), dx, dy);
    }

    private boolean superKeyPressed(int key, int scan, int modifiers) {
        return super.keyPressed(new KeyEvent(key, scan, modifiers));
    }

    private boolean superKeyReleased(int key, int scan, int modifiers) {
        return super.keyReleased(new KeyEvent(key, scan, modifiers));
    }

    private boolean superCharTyped(char c, int modifiers) {
        //? if >=26.1 {
        /^return super.charTyped(new CharacterEvent(c));
        ^///?} else {
        return super.charTyped(new CharacterEvent(c, modifiers));
        //?}
    }

    protected static boolean isShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    protected static boolean isControlDown() {
        return Minecraft.getInstance().hasControlDown();
    }

    protected static boolean isAltDown() {
        return Minecraft.getInstance().hasAltDown();
    }

    protected static boolean isPaste(int key, int modifiers) {
        return new KeyEvent(key, 0, modifiers).isPaste();
    }

    protected static boolean isCopy(int key, int modifiers) {
        return new KeyEvent(key, 0, modifiers).isCopy();
    }

    protected static boolean isCut(int key, int modifiers) {
        return new KeyEvent(key, 0, modifiers).isCut();
    }
    *///?} else {
    private boolean superMouseClicked(double mx, double my, int button) {
        return super.mouseClicked(mx, my, button);
    }

    private boolean superMouseReleased(double mx, double my, int button) {
        return super.mouseReleased(mx, my, button);
    }

    private boolean superMouseDragged(double mx, double my, int button, double dx, double dy) {
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    private boolean superKeyPressed(int key, int scan, int modifiers) {
        return super.keyPressed(key, scan, modifiers);
    }

    private boolean superKeyReleased(int key, int scan, int modifiers) {
        return super.keyReleased(key, scan, modifiers);
    }

    private boolean superCharTyped(char c, int modifiers) {
        return super.charTyped(c, modifiers);
    }

    protected static boolean isShiftDown() {
        return Screen.hasShiftDown();
    }

    protected static boolean isControlDown() {
        return Screen.hasControlDown();
    }

    protected static boolean isAltDown() {
        return Screen.hasAltDown();
    }

    protected static boolean isPaste(int key, int modifiers) {
        return Screen.isPaste(key);
    }

    protected static boolean isCopy(int key, int modifiers) {
        return Screen.isCopy(key);
    }

    protected static boolean isCut(int key, int modifiers) {
        return Screen.isCut(key);
    }
    //?}

    private void invalidateSize() {
        sizeIsInvalid = true;
        if (parent != null) parent.invalidateSize();
    }

    public void validateSize() {
        sizeIsInvalid = false;
        if (children.isEmpty()) {
            contentWidth = properWidth;
            contentHeight = properHeight;
            return;
        }
        var left = Integer.MAX_VALUE;
        var right = Integer.MIN_VALUE;
        var top = Integer.MAX_VALUE;
        var bottom = Integer.MIN_VALUE;
        for (int i = 0; i < children.size(); i++) {
            var child = children.get(i);
            left = Math.min(left, child.guiX);
            right = Math.max(right, child.guiX + child.getWidth());
            top = Math.min(top, child.guiY);
            bottom = Math.max(bottom, child.guiY + child.getHeight());
        }
        contentWidth = Math.max(properWidth, right - left);
        contentHeight = Math.max(properHeight, bottom - top);
    }
}

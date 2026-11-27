package net.axolabs.antique_atlas_reborn.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.axolabs.antique_atlas_reborn.api.client.AtlasClientAPI;
import com.mojang.math.Axis;
import net.axolabs.antique_atlas_reborn.client.AtlasTurn;
import net.axolabs.antique_atlas_reborn.client.CaveView;
import net.axolabs.antique_atlas_reborn.client.Textures;
import net.axolabs.antique_atlas_reborn.client.TileBatch;
import net.axolabs.antique_atlas_reborn.client.TileRenderIterator;
import net.axolabs.antique_atlas_reborn.client.TileReveal;
import net.axolabs.antique_atlas_reborn.client.diorama.DioramaInkRenderer;
import net.axolabs.antique_atlas_reborn.client.render.GuiBuffer;
import net.axolabs.antique_atlas_reborn.client.render.GuiRender;
import net.axolabs.antique_atlas_reborn.client.render.PoseUtil;
import net.axolabs.antique_atlas_reborn.config.AtlasConfig;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.axolabs.antique_atlas_reborn.gui.base.GuiComponent;
import net.axolabs.antique_atlas_reborn.gui.base.GuiScrollBox;
import net.axolabs.antique_atlas_reborn.item.AtlasItem;
import net.axolabs.antique_atlas_reborn.marker.DimensionMarkersData;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.network.c2s.PutBrowsingPositionC2SPacket;
import net.axolabs.antique_atlas_reborn.structure.client.MagicMarker;
import net.axolabs.antique_atlas_reborn.structure.client.StructureClientStorage;
import net.axolabs.antique_atlas_reborn.texture.ITexture;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.axolabs.antique_atlas_reborn.util.ColorUtil;
import net.axolabs.antique_atlas_reborn.util.DioramaUtil;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class GuiAtlas extends GuiComponent {
    private static final int KEY_KEYPAD_SUBTRACT = InputConstants.getKey("key.keyboard.keypad.subtract").getValue();
    public static final int MINIMAP_WIDTH = 310;
    public static final int MINIMAP_HEIGHT = 218;
    public static final int WIDTH = 340;
    public static final int HEIGHT = 218;
    public static final int MARKER_SIZE = 32;

    private static final int MAP_BORDER_WIDTH = 17;
    private static final int MAP_BORDER_HEIGHT = 11;
    private static final int MAP_WIDTH = WIDTH - MAP_BORDER_WIDTH * 2;
    private static final int MAP_HEIGHT = 194;
    // ширина растворения тайлов в пергамент у рамки
    private static final int MAP_EDGE_FADE = 18;
    // полностью прозрачное окно book_frame.png (310x218, рисуется растянутой до WIDTH x HEIGHT):
    // затухание тайлов должно закончиться ровно там, где начинается собственная кромка рамки
    private static final float FRAME_SCALE_X = WIDTH / 310f;
    private static final float FRAME_SCALE_Y = HEIGHT / 218f;
    private static final float FRAME_WINDOW_LEFT = 22 * FRAME_SCALE_X;
    private static final float FRAME_WINDOW_TOP = 17 * FRAME_SCALE_Y;
    private static final float FRAME_WINDOW_RIGHT = 287 * FRAME_SCALE_X;
    private static final float FRAME_WINDOW_BOTTOM = 199 * FRAME_SCALE_Y;
    private static final int COMPASS_ROSE_MARGIN_X = 8;
    private static final int COMPASS_ROSE_MARGIN_Y = 7;

    private static final float PLAYER_ROTATION_STEPS = 16;
    private static final int PLAYER_ICON_WIDTH = 7;
    private static final int PLAYER_ICON_HEIGHT = 8;
    private static final double ICON_SCALE = 1;
    private static final double MIN_SCALE_THRESHOLD = 0.5;
    // с Diorama атлас не отдаляется дальше «4c»: мельче диорама — шум, а Diorama пекла бы слишком много тайлов
    private static final double DIORAMA_MIN_SCALE = 0.25;
    private static final long DIORAMA_BLEND_MS = 300;
    // поворот розы ветров при смене стороны диорамы
    private static final long ROSE_TURN_MS = 450;
    // высота, по которой сверяются X/Z диорамы чужого измерения (свою берём у мира игрока)
    private static final int NETHER_SEA_LEVEL = 32;
    private static final int DEFAULT_SEA_LEVEL = 63;
    private static final int STRUCTURE_MARKER_MARGIN = 64;
    // иконка волшебной карты 8x8, целочисленно x2
    private static final int MAGIC_MARKER_SIZE = MagicMarker.ICON_SIZE * 2;
    private static final int MAGIC_MARKER_HALF = MAGIC_MARKER_SIZE / 2;
    private static final int NAVIGATE_STEP = 24;
    private static final int BOOKMARK_X = WIDTH - 10;
    private static final int TURN_BOOKMARK_Y = 90;
    private static final int MARKER_LIST_STEP = 20;
    private static final int DIMENSION_LIST_STEP = GuiDimensionBookmark.WIDTH + 2;
    private static final int CAVE_BOOKMARK_GAP = 1;
    private static final List<ResourceKey<Level>> DIMENSION_ORDER = List.of(Level.OVERWORLD, Level.NETHER, Level.END);
    private static final Comparator<ResourceKey<Level>> DIMENSION_SORT = Comparator
            .comparingInt((ResourceKey<Level> dim) -> {
                var index = DIMENSION_ORDER.indexOf(dim);
                return index < 0 ? DIMENSION_ORDER.size() : index;
            })
            .thenComparing(dim -> dim.location().toString());

    private static final Component HIDE_MARKERS = Component.translatable("gui.antique_atlas_reborn.hideMarkers");
    private static final Component SHOW_MARKERS = Component.translatable("gui.antique_atlas_reborn.showMarkers");

    private final TileRenderIterator tileIterator = new TileRenderIterator();
    private final TileBatch tileBatch = new TileBatch();
    private final DioramaInkRenderer dioramaInk = new DioramaInkRenderer();

    private final GuiBookmarkButton btnAddMarker;
    private final GuiBookmarkButton btnDelMarker;
    private final GuiBookmarkButton btnShowMarkers;
    private final GuiBookmarkButton btnPosMarker;
    private final GuiTextBookmarkButton btnScale;
    private final GuiBookmarkButton btnTurn;
    private final GuiScrollBox markerList = new GuiScrollBox(true, MARKER_LIST_STEP);
    private final GuiScrollBox dimensionList = new GuiScrollBox(false, DIMENSION_LIST_STEP);
    private final List<GuiDimensionBookmark> dimensionBookmarks = new ArrayList<>();
    private final List<GuiCaveBookmark> caveBookmarks = new ArrayList<>();
    private final GuiMarkerFinalizer markerFinalizer = new GuiMarkerFinalizer(this::onMarkerSelectionChanged);
    private final GuiBlinkingMarker blinkingIcon = new GuiBlinkingMarker();
    private final GuiCursor eraser = new GuiCursor(Textures.ERASER, 12, 14, 2, 11);

    private State state = State.NORMAL;
    private boolean pointerOnPlayer = true;
    private @Nullable ResourceKey<Level> viewedDimension;
    /** Число миров атласа и непустых слоёв пещер на момент сборки закладок измерений. */
    private int knownDimensionCount;

    /** Смещение тайла (0,0) от центра карты, в GUI-пикселях. */
    private int mapOffsetX;
    private int mapOffsetY;
    private boolean dragging;
    private double dragDeltaX;
    private double dragDeltaY;

    private boolean hasTarget;
    private int targetX;
    private int targetZ;

    /** Выбранная сторона диорамы ({@link AtlasTurn}): смещение карты хранится без поворота, поворачивается при выводе. */
    private int turns;
    /** Сторона, по которой сейчас стоят тайлы, метки и клики: догоняет turns, когда диорама допеклась. */
    private int shownTurns;
    /** Роза ветров доворачивается от roseFrom градусов к 0 за ROSE_TURN_MS. */
    private float roseFrom;
    private long roseStart = Long.MIN_VALUE;
    /** GUI-пикселей на блок. */
    private double mapScale;
    private int tileHalfSize;
    private int tileToChunkScale;
    private int scaleClipIndex;
    private double guiScale = 1;
    /** Доля диорамы на странице, 0 — плоские тайлы; плавно идёт к цели за DIORAMA_BLEND_MS. */
    private float dioramaBlend;
    private long lastBlendFrame;

    private @Nullable LocalPlayer player;
    private ItemStack stack = ItemStack.EMPTY;
    /** Волшебный атлас: видит все известные структуры с иконками волшебной карты. */
    private boolean magic;
    private @Nullable WorldData worldData;
    /** Поверхность измерения: по ней видимость меток (в слое пещер метки — реального измерения). */
    private @Nullable WorldData markerWorldData;
    private @Nullable DimensionMarkersData localMarkersData;
    private @Nullable DimensionMarkersData globalMarkersData;
    private @Nullable Marker hoveredMarker;


    public GuiAtlas() {
        setSize(WIDTH, HEIGHT);
        setMapScale(0.5);

        btnAddMarker = bookmark(Textures.ICON_ADD_MARKER, "addMarker", DyeColor.RED, 14);
        btnAddMarker.addListener(this::onAddMarker);

        btnDelMarker = bookmark(Textures.ICON_DELETE_MARKER, "delMarker", DyeColor.YELLOW, 33);
        btnDelMarker.addListener(() -> toggleState(State.DELETING_MARKER));

        btnShowMarkers = bookmark(Textures.ICON_HIDE_MARKERS, "hideMarkers", DyeColor.GREEN, 52);
        btnShowMarkers.addListener(() -> toggleState(State.HIDING_MARKERS));

        btnScale = addChild(new GuiTextBookmarkButton(Component.translatable("gui.antique_atlas_reborn.scale")));
        btnScale.offsetGuiCoords(BOOKMARK_X, 71);
        btnScale.addListener(() -> setMapScale(1));

        btnTurn = new GuiBookmarkButton(Textures.ICON_TURN_MAP, Component.translatable("gui.antique_atlas_reborn.turnMap"), DyeColor.LIGHT_BLUE);
        btnTurn.addListener(this::onTurn);

        btnPosMarker = bookmark(Textures.ICON_POS_MARKER, "posMarker", DyeColor.GRAY, 179);
        btnPosMarker.addListener(() -> {
            if (state != State.NORMAL || player == null) return;
            if (!isViewingPlayerDimension()) switchDimension(player.level().dimension());
            setTargetPosition(player.getBlockX(), player.getBlockZ());
            pointerOnPlayer = true;
        });

        addChild(markerList).setRelativeCoords(-10, 14);
        markerList.getViewport().setSize(21, 178);

        addChild(dimensionList).setRelativeCoords(MAP_BORDER_WIDTH + 8, MAP_BORDER_HEIGHT + MAP_HEIGHT + 3);
        var dimensionsOnScreen = (MAP_WIDTH - 20) / DIMENSION_LIST_STEP;
        dimensionList.getViewport().setSize(dimensionsOnScreen * DIMENSION_LIST_STEP - 2, GuiDimensionBookmark.HEIGHT);
        updateScaleButton();
    }

    private GuiBookmarkButton bookmark(ITexture icon, String key, DyeColor color, int y) {
        var button = addChild(new GuiBookmarkButton(icon, Component.translatable("gui.antique_atlas_reborn." + key), color));
        button.offsetGuiCoords(BOOKMARK_X, y);
        return button;
    }

    public GuiAtlas prepareToOpen(ItemStack stack) {
        this.stack = stack;
        this.magic = AtlasItem.isMagic(stack);
        this.player = Minecraft.getInstance().player;
        // под землёй атлас сразу открывается на слое пещер
        this.viewedDimension = player == null ? null : CaveView.compute(player.level(), player);
        this.turns = turnsFor(viewedDimension);
        this.shownTurns = turns;
        this.roseStart = Long.MIN_VALUE;
        state = State.NORMAL;
        hoveredMarker = null;
        dragging = false;
        hasTarget = false;
        // при открытии сначала плоские тайлы, диорама проявляется поверх — без пустой страницы
        dioramaBlend = 0;
        lastBlendFrame = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        refreshData();
        if (AtlasConfig.DO_SAVE_BROWSING_POS.get() || player == null) {
            loadSavedBrowsingPosition();
        } else {
            mapOffsetX = (int) Math.round(-player.getBlockX() * mapScale);
            mapOffsetY = (int) Math.round(-player.getBlockZ() * mapScale);
            pointerOnPlayer = true;
        }
        return this;
    }

    public void loadSavedBrowsingPosition() {
        dragging = false;
        if (worldData == null) return;
        setMapScale(worldData.getBrowsingZoom());
        mapOffsetX = worldData.getBrowsingX();
        mapOffsetY = worldData.getBrowsingY();
        // слой пещер, который ещё ни разу не листали, открывается на игроке, а не на (0, 0)
        if (player != null && CaveLayers.isCaves(worldData.world) && isViewingPlayerDimension()
                && worldData.getBrowsingX() == 0 && worldData.getBrowsingY() == 0) {
            mapOffsetX = (int) Math.round(-player.getBlockX() * mapScale);
            mapOffsetY = (int) Math.round(-player.getBlockZ() * mapScale);
        }
    }

    @Override
    protected void init() {
        guiScale = minecraft.getWindow().getGuiScale();
        setGuiCoords((width - WIDTH + 5) / 2, (height - HEIGHT) / 2);
        super.init();
        updateTurnBookmark();
        rebuildBookmarks();
        rebuildDimensionBookmarks();
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    public void updateBookmarkerList() {
        refreshData();
        rebuildBookmarks();
    }

    private void rebuildBookmarks() {
        markerList.getViewport().removeAllContent();
        var data = localMarkersData;
        if (data != null) {
            var y = 0;
            for (var marker : data.getAllMarkers()) {
                if (!marker.isVisibleAhead() || marker.isGlobal()) continue;
                var bookmark = markerList.getViewport().addContent(new GuiMarkerBookmark(marker));
                bookmark.addListener(() -> onBookmarkClick(marker));
                bookmark.setRelativeY(y);
                y += MARKER_LIST_STEP;
            }
        }
        markerList.setScrollPos(0);
    }

    private void rebuildDimensionBookmarks() {
        dimensionList.getViewport().removeAllContent();
        dimensionBookmarks.clear();
        caveBookmarks.clear();
        knownDimensionCount = 0;
        if (player == null) return;

        var dimensions = new ArrayList<ResourceKey<Level>>();
        var atlasData = AtlasStorage.TILES.getData(getAtlasID(), player.level());
        if (atlasData != null) {
            for (var world : atlasData.getVisitedWorlds()) {
                var base = CaveLayers.baseOf(world);
                if (!dimensions.contains(base)) dimensions.add(base);
            }
            knownDimensionCount = dimensionSignature();
        }
        var current = player.level().dimension();
        if (!dimensions.contains(current)) dimensions.add(current);
        dimensions.sort(DIMENSION_SORT);

        var x = 0;
        for (var dimension : dimensions) {
            var bookmark = dimensionList.getViewport().addContent(new GuiDimensionBookmark(dimension));
            bookmark.setSelected(dimension.equals(viewedDimension));
            bookmark.addListener(() -> switchDimension(dimension));
            bookmark.setRelativeX(x);
            dimensionBookmarks.add(bookmark);
            x += GuiDimensionBookmark.WIDTH;

            if (showsCaveBookmark(dimension, current)) {
                var caves = dimensionList.getViewport().addContent(new GuiCaveBookmark(dimension, bookmark.getTitle()));
                caves.setSelected(caves.getLayer().equals(viewedDimension));
                caves.addListener(() -> switchDimension(caves.getLayer()));
                caves.setRelativeX(x + CAVE_BOOKMARK_GAP);
                caveBookmarks.add(caves);
                x += CAVE_BOOKMARK_GAP + GuiCaveBookmark.WIDTH;
            }
            x += DIMENSION_LIST_STEP - GuiDimensionBookmark.WIDTH;
        }
        dimensionList.setScrollPos(0);
    }

    /** Слой пещер: всегда у текущего измерения игрока (если включён) и у измерений, где он уже не пуст. */
    private boolean showsCaveBookmark(ResourceKey<Level> dimension, ResourceKey<Level> current) {
        if (player == null || !CaveLayers.hasCaves(dimension, true)) return false;
        if (dimension.equals(current) && AtlasConfig.DO_MAP_CAVES.get()) return true;
        if (CaveLayers.of(dimension).equals(viewedDimension)) return true;
        var atlasData = AtlasStorage.TILES.getData(getAtlasID(), player.level());
        return atlasData != null && atlasData.getVisitedWorlds().contains(CaveLayers.of(dimension))
                && !atlasData.getWorldData(CaveLayers.of(dimension)).isEmpty();
    }

    /** Меняется, когда появляется новый мир атласа или слой пещер перестаёт быть пустым. */
    private int dimensionSignature() {
        if (player == null) return 0;
        var atlasData = AtlasStorage.TILES.getData(getAtlasID(), player.level());
        if (atlasData == null) return 0;
        var worlds = atlasData.getVisitedWorlds();
        int signature = worlds.size();
        for (var world : worlds) {
            if (CaveLayers.isCaves(world) && !atlasData.getWorldData(world).isEmpty()) signature += 1 << 16;
        }
        return signature;
    }

    private void switchDimension(ResourceKey<Level> dimension) {
        if (dimension.equals(viewedDimension)) return;
        saveBrowsingPosition();
        viewedDimension = dimension;
        turns = turnsFor(dimension);
        shownTurns = turns;
        roseStart = Long.MIN_VALUE;
        updateTurnBookmark();
        state = State.NORMAL;
        switchTo(State.NORMAL);
        hoveredMarker = null;
        hasTarget = false;
        dragging = false;
        pointerOnPlayer = false;
        refreshData();
        rebuildBookmarks();
        loadSavedBrowsingPosition();
        for (var bookmark : dimensionBookmarks) {
            bookmark.setSelected(bookmark.getDimension().equals(dimension));
        }
        for (var bookmark : caveBookmarks) {
            bookmark.setSelected(bookmark.getLayer().equals(dimension));
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    /** Измерение игрока или его слой пещер: игрок рисуется, метки ставятся. */
    private boolean isViewingPlayerDimension() {
        return player != null && viewedDimension != null && player.level().dimension().equals(CaveLayers.baseOf(viewedDimension));
    }

    private void saveBrowsingPosition() {
        if (player == null || worldData == null || viewedDimension == null) return;
        worldData.setBrowsingPosition(mapOffsetX, mapOffsetY, mapScale);
        new PutBrowsingPositionC2SPacket(getAtlasID(), viewedDimension,
                mapOffsetX, mapOffsetY, mapScale).send();
    }

    /** Поворот есть только у диорамы поверхности: пещеры — плоские тайлы, всегда с севера. */
    private static int turnsFor(@Nullable ResourceKey<Level> dimension) {
        return dimension != null && CaveLayers.isCaves(dimension) ? 0 : AtlasTurn.get();
    }

    private void updateTurnBookmark() {
        removeChild(btnTurn);
        var shown = DioramaUtil.isActive() && viewedDimension != null && !CaveLayers.isCaves(viewedDimension);
        if (shown) addChild(btnTurn).setRelativeCoords(BOOKMARK_X, TURN_BOOKMARK_Y);
    }

    /** Сторона — следующая по часовой. Карта перейдёт на неё, когда Diorama испечёт новую сторону. */
    private void onTurn() {
        turns = AtlasTurn.next();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    /** Тайлы, метки и клики переходят на выбранную сторону вместе с картинкой диорамы; роза ветров доворачивается. */
    private void syncShownTurns() {
        if (shownTurns == turns || dioramaInk.isTurning()) return;
        var rose = roseDegrees();
        shownTurns = turns;
        roseFrom = Mth.wrapDegrees(rose - AtlasTurn.degrees(shownTurns));
        roseStart = Util.getMillis();
    }

    /** Угол розы ветров сейчас, градусы GUI (по часовой). */
    private float roseDegrees() {
        var base = AtlasTurn.degrees(shownTurns);
        if (roseStart == Long.MIN_VALUE) return base;
        var t = (Util.getMillis() - roseStart) / (float) ROSE_TURN_MS;
        if (t >= 1) {
            roseStart = Long.MIN_VALUE;
            return base;
        }
        var eased = t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
        return base + roseFrom * (1 - eased);
    }

    private void onBookmarkClick(Marker marker) {
        if (state == State.NORMAL) {
            setTargetPosition(marker.getX(), marker.getZ());
            pointerOnPlayer = false;
        } else if (state == State.DELETING_MARKER) {
            deleteMarker(marker);
            switchTo(State.NORMAL);
        }
    }

    private void onAddMarker() {
        if (state == State.PLACING_MARKER) {
            switchTo(State.NORMAL);
            return;
        }
        if (!isViewingPlayerDimension()) {
            btnAddMarker.setSelected(false);
            return;
        }
        if (isShiftDown() && player != null) {
            switchTo(State.NORMAL);
            openFinalizer(player.getBlockX(), player.getBlockZ(),
                    screenX(player.getBlockX(), player.getBlockZ()), screenY(player.getBlockX(), player.getBlockZ()));
            return;
        }
        switchTo(State.PLACING_MARKER);
    }

    private void onMarkerSelectionChanged(GuiMarkerFinalizer finalizer) {
        blinkingIcon.setMarker(finalizer.getSelectedType(), finalizer.getSelectedColor());
    }

    private void openFinalizer(int worldX, int worldZ, int screenX, int screenY) {
        if (player == null) return;
        markerFinalizer.setMarkerData(player.level(), getAtlasID(), worldX, worldZ);
        markerFinalizer.setAnchorScreenX(screenX);
        addChild(markerFinalizer);
        blinkingIcon.setMarker(markerFinalizer.getSelectedType(), markerFinalizer.getSelectedColor());
        addChildBehind(markerFinalizer, blinkingIcon).setRelativeCoords(
                screenX - getGuiX() - MARKER_SIZE / 2,
                screenY - getGuiY() - MARKER_SIZE / 2);
        KeyMapping.releaseAll();
    }

    private boolean isFinalizerOpen() {
        return markerFinalizer.getParent() == this;
    }

    private boolean isPlacingMarker() {
        return state == State.PLACING_MARKER || isFinalizerOpen();
    }

    private void deleteMarker(Marker marker) {
        if (player == null) return;
        AtlasClientAPI.getMarkerAPI().deleteMarker(player.level(), getAtlasID(), marker.getId());
        player.level().playSound(player, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                SoundSource.AMBIENT, 1F, 0.5F);
        hoveredMarker = null;
    }

    private void toggleState(State target) {
        switchTo(state == target ? State.NORMAL : target);
    }

    private void switchTo(State next) {
        state = next;
        btnAddMarker.setSelected(next == State.PLACING_MARKER);
        btnDelMarker.setSelected(next == State.DELETING_MARKER);
        btnShowMarkers.setSelected(false);
        btnShowMarkers.setTitle(next == State.HIDING_MARKERS ? SHOW_MARKERS : HIDE_MARKERS);
        btnShowMarkers.setIconTexture(next == State.HIDING_MARKERS ? Textures.ICON_SHOW_MARKERS : Textures.ICON_HIDE_MARKERS);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (isFinalizerOpen()) {
            super.mouseClicked(mx, my, button);
            return true;
        }
        if (super.mouseClicked(mx, my, button)) return true;

        if (button == 1 && state == State.NORMAL) {
            onClose();
            return true;
        }

        var overMap = isMouseOverMap(mx, my);
        if (state == State.NORMAL || state == State.HIDING_MARKERS) {
            if (!overMap || button != 0 || hoveredMarker != null) return false;
            pointerOnPlayer = false;
            dragging = true;
            hasTarget = false;
            return true;
        }

        if (button == 0 && overMap) {
            var marker = hoveredMarker;
            var local = marker != null && !marker.isGlobal();
            switch (state) {
                case PLACING_MARKER -> {
                    switchTo(State.NORMAL);
                    openFinalizer(worldX(mx, my), worldZ(mx, my), (int) mx, (int) my);
                    return true;
                }
                case DELETING_MARKER -> {
                    if (local) deleteMarker(marker);
                }
                default -> {
                }
            }
        }
        switchTo(State.NORMAL);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        var wasDragging = dragging;
        dragging = false;
        dragDeltaX = 0;
        dragDeltaY = 0;
        return super.mouseReleased(mx, my, button) || wasDragging;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging || isPlacingMarker()) return super.mouseDragged(mx, my, button, dx, dy);
        dragDeltaX += dx;
        dragDeltaY += dy;
        var stepX = (int) dragDeltaX;
        var stepY = (int) dragDeltaY;
        mapOffsetX += (int) AtlasTurn.x(shownTurns, stepX, stepY);
        mapOffsetY += (int) AtlasTurn.z(shownTurns, stepX, stepY);
        dragDeltaX -= stepX;
        dragDeltaY -= stepY;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (super.mouseScrolled(mx, my, dx, dy)) return true;
        if (dy == 0 || isPlacingMarker()) return false;

        var zoomIn = dy > 0 != AtlasConfig.DO_REVERSE_WHEEL_ZOOM.get();
        var anchorX = 0.0;
        var anchorY = 0.0;
        if (isMouseOverMap(mx, my)) {
            anchorX = mx - getMapCenterX();
            anchorY = my - getMapCenterY();
        }
        setMapScale(zoomIn ? mapScale * 2 : mapScale / 2, AtlasTurn.x(shownTurns, anchorX, anchorY), AtlasTurn.z(shownTurns, anchorX, anchorY));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (isFinalizerOpen()) return super.keyPressed(key, scan, modifiers);
        // минуса на цифровом блоке нет среди констант InputConstants — код берётся по имени (у SDL и GLFW он разный)
        if (key == KEY_KEYPAD_SUBTRACT) {
            zoomMap(0.5);
            return true;
        }
        switch (key) {
            case InputConstants.KEY_UP -> navigateMap(0, NAVIGATE_STEP);
            case InputConstants.KEY_DOWN -> navigateMap(0, -NAVIGATE_STEP);
            case InputConstants.KEY_LEFT -> navigateMap(NAVIGATE_STEP, 0);
            case InputConstants.KEY_RIGHT -> navigateMap(-NAVIGATE_STEP, 0);
            case InputConstants.KEY_EQUALS, InputConstants.KEY_ADD -> zoomMap(2);
            case InputConstants.KEY_MINUS -> zoomMap(0.5);
            case InputConstants.KEY_ESCAPE -> {
                if (state == State.NORMAL || state == State.HIDING_MARKERS) {
                    onClose();
                } else {
                    switchTo(State.NORMAL);
                }
            }
            default -> {
                for (var bind : Minecraft.getInstance().options.keyHotbarSlots) {
                    //? if >=1.21.9 {
                    /*if (!bind.matches(new net.minecraft.client.input.KeyEvent(key, scan, modifiers))) continue;
                    *///?} else {
                    if (!bind.matches(key, scan)) continue;
                    //?}
                    onClose();
                    return true;
                }
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (player == null) return;
        if (hasTarget) {
            var tx = (int) (-targetX * mapScale);
            var ty = (int) (-targetZ * mapScale);
            mapOffsetX = approach(mapOffsetX, tx);
            mapOffsetY = approach(mapOffsetY, ty);
            hasTarget = mapOffsetX != tx || mapOffsetY != ty;
        }
        if (refreshData()) rebuildBookmarks();
        var atlasData = AtlasStorage.TILES.getData(getAtlasID(), player.level());
        if (atlasData != null && dimensionSignature() != knownDimensionCount) rebuildDimensionBookmarks();
    }

    private static int approach(int value, int target) {
        if (Math.abs(target - value) <= NAVIGATE_STEP) return target;
        return value + (target > value ? NAVIGATE_STEP : -NAVIGATE_STEP);
    }

    /** @return true, если сменился объект локальных меток. */
    private boolean refreshData() {
        if (player == null) {
            worldData = null;
            markerWorldData = null;
            globalMarkersData = null;
            var changed = localMarkersData != null;
            localMarkersData = null;
            return changed;
        }
        var level = player.level();
        if (viewedDimension == null) viewedDimension = level.dimension();
        var dim = viewedDimension;
        // метки всегда в реальном измерении: в слое пещер показываются метки его измерения
        var markerDim = CaveLayers.baseOf(dim);
        var atlasId = getAtlasID();

        var atlasData = AtlasStorage.TILES.getData(atlasId, level);
        worldData = atlasData == null ? null : atlasData.getWorldData(dim);
        markerWorldData = atlasData == null ? null : atlasData.getWorldData(markerDim);
        dim = markerDim;
        var global = AtlasStorage.GLOBAL_MARKERS.getClientData();
        globalMarkersData = global == null ? null : global.getMarkersDataInWorld(dim);
        var local = AtlasStorage.MARKERS.getClientMarkersData(atlasId);
        var newLocal = local == null ? null : local.getMarkersDataInWorld(dim);
        var changed = newLocal != localMarkersData;
        localMarkersData = newLocal;
        return changed;
    }

    private void zoomMap(double factor) {
        setMapScale(mapScale * factor);
    }

    private void navigateMap(int dx, int dy) {
        mapOffsetX += (int) AtlasTurn.x(shownTurns, dx, dy);
        mapOffsetY += (int) AtlasTurn.z(shownTurns, dx, dy);
        hasTarget = false;
        pointerOnPlayer = false;
    }

    private void setTargetPosition(int x, int z) {
        targetX = x;
        targetZ = z;
        hasTarget = true;
    }

    public void setMapScale(double scale) {
        setMapScale(scale, 0, 0);
    }

    /** anchorX/anchorY — точка относительно центра карты, которая остаётся на месте при зуме. */
    private void setMapScale(double scale, double anchorX, double anchorY) {
        var oldScale = mapScale;
        mapScale = Mth.clamp(scale, minScale(), AtlasConfig.MAX_SCALE.get());
        if (oldScale == mapScale) return;

        if (mapScale >= MIN_SCALE_THRESHOLD) {
            tileHalfSize = (int) Math.round(8 * mapScale);
            tileToChunkScale = 1;
        } else {
            tileHalfSize = (int) Math.round(8 * MIN_SCALE_THRESHOLD);
            tileToChunkScale = (int) Math.round(MIN_SCALE_THRESHOLD / mapScale);
        }

        if (oldScale > 0) {
            var ratio = mapScale / oldScale;
            mapOffsetX = (int) Math.round(anchorX - (anchorX - mapOffsetX) * ratio);
            mapOffsetY = (int) Math.round(anchorY - (anchorY - mapOffsetY) * ratio);
        }
        scaleClipIndex = 31 - Integer.numberOfLeadingZeros((int) (mapScale * 8192)) - 13;
        updateScaleButton();
    }

    private double minScale() {
        var min = AtlasConfig.MIN_SCALE.get();
        return DioramaUtil.isActive() ? Math.max(min, DIORAMA_MIN_SCALE) : min;
    }

    /**
     * Готовит диораму страницы и плавно ведёт долю диорамы к 1 (доступна) или 0 (плоские тайлы).
     * Пещеры всегда рисуются плоскими тайлами: срез Diorama на одной высоте цеплял поверхность.
     */
    private float prepareDiorama(GuiGraphics graphics) {
        var available = false;
        if (DioramaUtil.isActive() && player != null && worldData != null && viewedDimension != null
                && !CaveLayers.isCaves(viewedDimension)) {
            var here = player.level().dimension().equals(viewedDimension);
            var groundY = here ? player.level().getSeaLevel()
                    : Level.NETHER.equals(viewedDimension) ? NETHER_SEA_LEVEL : DEFAULT_SEA_LEVEL;
            available = dioramaInk
                    .area(getMapLeft(), getMapTop(), getMapRight(), getMapBottom(), getMapCenterX(), getMapCenterY())
                    .fade(getGuiX() + FRAME_WINDOW_LEFT, getGuiY() + FRAME_WINDOW_TOP,
                            getGuiX() + FRAME_WINDOW_RIGHT, getGuiY() + FRAME_WINDOW_BOTTOM, MAP_EDGE_FADE)
                    .circle(0, 0, 0, 1)
                    .view(-mapOffsetX / mapScale, -mapOffsetY / mapScale, mapScale, groundY)
                    .layer(DioramaUtil.SURFACE)
                    .turns(turns)
                    .prepare(graphics, viewedDimension, viewedDimension, worldData);
        }
        var now = Util.getMillis();
        var step = lastBlendFrame == 0 ? 0 : (now - lastBlendFrame) / (float) DIORAMA_BLEND_MS;
        lastBlendFrame = now;
        dioramaBlend = Mth.clamp(dioramaBlend + (available ? step : -step), 0, 1);
        if (!dioramaInk.hasImage()) dioramaBlend = 0;
        return dioramaBlend;
    }

    private void updateScaleButton() {
        if (btnScale == null) return;
        var scale = MapScale.fromScale(mapScale);
        if (scale != null) btnScale.setScale(scale);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if >=1.21.6 {
        /*renderBlurredBackground(graphics);
        *///?} else {
        //? if >=1.20.5 {
        renderBlurredBackground(partialTick);
        //?} else {
        /*graphics.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
        *///?}
        //?}
        btnPosMarker.setSelected(pointerOnPlayer && isViewingPlayerDimension());
        // стиль могли сменить в настройках: с диорамой мельче «4c» не отдаляем
        if (mapScale < minScale()) setMapScale(minScale());

        GuiRender.color(1, 1, 1, 1);
        Textures.BOOK.draw(graphics, getGuiX(), getGuiY(), WIDTH, HEIGHT);
        if (player == null || worldData == null) return;

        GuiRender.enableBlend();
        if (state == State.DELETING_MARKER) GuiRender.color(1, 1, 1, 0.5f);

        // диорама рисует в свои буферы, поэтому до scissor карты
        var diorama = prepareDiorama(graphics);
        syncShownTurns();
        graphics.enableScissor(getMapLeft(), getMapTop(), getMapRight(), getMapBottom());
        var step = tileToChunkScale;
        var padding = 2 * tileHalfSize;
        var chunkPx = mapScale * 16;
        // повёрнутая на четверть карта по миру шире по Z и уже по X
        var spanX = (shownTurns % 2 == 0 ? MAP_WIDTH : MAP_HEIGHT) / 2d + padding;
        var spanZ = (shownTurns % 2 == 0 ? MAP_HEIGHT : MAP_WIDTH) / 2d + padding;
        var startX = Math.floorDiv((int) Math.floor(-(spanX + mapOffsetX) / chunkPx), step) * step;
        var startZ = Math.floorDiv((int) Math.floor(-(spanZ + mapOffsetY) / chunkPx), step) * step;
        var endX = Math.floorDiv((int) Math.ceil((spanX - mapOffsetX) / chunkPx), step) * step;
        var endZ = Math.floorDiv((int) Math.ceil((spanZ - mapOffsetY) / chunkPx), step) * step;
        // переход тайлы <-> диорама: тайлы гаснут, диорама проявляется умножением на бумагу
        if (diorama < 1) renderTiles(graphics, worldData, startX, startZ, endX, endZ, 1 - diorama);
        // в режиме удаления меток страница приглушается: у умножения нет альфы, поэтому ближе к белому
        if (diorama > 0) dioramaInk.blit(graphics, diorama * (state == State.DELETING_MARKER ? 0.5f : 1));

        GuiRender.color(1, 1, 1, 1);
        Textures.BOOK_FRAME.draw(graphics, getGuiX(), getGuiY(), WIDTH, HEIGHT);
        renderCompassRose(graphics);

        hoveredMarker = null;
        var hoverAllowed = !isFinalizerOpen() && isMouseOverMap(mouseX, mouseY);
        var bucketStartX = DimensionMarkersData.toBucket(startX) - 1;
        var bucketStartZ = DimensionMarkersData.toBucket(startZ) - 1;
        var bucketEndX = DimensionMarkersData.toBucket(endX) + 1;
        var bucketEndZ = DimensionMarkersData.toBucket(endZ) + 1;
        renderStructureMarkers(graphics, mouseX, mouseY, hoverAllowed);
        if (magic) renderMagicMarkers(graphics, mouseX, mouseY, hoverAllowed);
        renderMarkers(graphics, globalMarkersData, bucketStartX, bucketStartZ, bucketEndX, bucketEndZ, mouseX, mouseY, hoverAllowed);
        renderMarkers(graphics, localMarkersData, bucketStartX, bucketStartZ, bucketEndX, bucketEndZ, mouseX, mouseY, hoverAllowed);
        graphics.disableScissor();

        Textures.BOOK_FRAME_NARROW.draw(graphics, getGuiX(), getGuiY(), WIDTH, HEIGHT);
        if (state != State.HIDING_MARKERS && isViewingPlayerDimension()) renderPlayer(graphics, player);

        super.render(graphics, mouseX, mouseY, partialTick);

        GuiRender.enableBlend();
        switch (state) {
            case PLACING_MARKER -> renderPlacingPreview(graphics, mouseX, mouseY);
            case DELETING_MARKER -> eraser.draw(graphics, mouseX, mouseY);
            default -> {
            }
        }
        GuiRender.color(1, 1, 1, 1);
        GuiRender.disableBlend();
    }

    private void renderTiles(GuiGraphics graphics, WorldData data, int startX, int startZ, int endX, int endZ, float alpha) {
        var tiles = tileIterator
                .setOverlay(StructureClientStorage.getTiles(viewedDimension))
                .setReveal(TileReveal.get(viewedDimension))
                .reset(data, startX, startZ, endX, endZ, tileToChunkScale);
        var originX = getMapCenterX() + (int) ((startX << 4) * mapScale) + mapOffsetX;
        var originY = getMapCenterY() + (int) ((startZ << 4) * mapScale) + mapOffsetY;

        // у рамки тайлы растворяются в пергамент, как край неразведанного; тайлы кладутся без поворота,
        // поэтому и окно затухания — повёрнутое обратно
        var cx = getMapCenterX();
        var cy = getMapCenterY();
        var u0 = getGuiX() + FRAME_WINDOW_LEFT - cx;
        var w0 = getGuiY() + FRAME_WINDOW_TOP - cy;
        var u1 = getGuiX() + FRAME_WINDOW_RIGHT - cx;
        var w1 = getGuiY() + FRAME_WINDOW_BOTTOM - cy;
        var x0 = AtlasTurn.x(shownTurns, u0, w0);
        var z0 = AtlasTurn.z(shownTurns, u0, w0);
        var x1 = AtlasTurn.x(shownTurns, u1, w1);
        var z1 = AtlasTurn.z(shownTurns, u1, w1);
        tileBatch.fade((float) (cx + Math.min(x0, x1)), (float) (cy + Math.min(z0, z1)),
                (float) (cx + Math.max(x0, x1)), (float) (cy + Math.max(z0, z1)), MAP_EDGE_FADE).alpha(alpha);
        while (tiles.hasNext()) {
            var quartet = tiles.next();
            for (int i = 0; i < 4; i++) {
                var subtile = quartet.get(i);
                if (subtile == null || subtile.texture == null || subtile.isInvisible()) continue;
                tileBatch.addSubTile(subtile, originX + subtile.x * tileHalfSize, originY + subtile.y * tileHalfSize, tileHalfSize);
            }
        }
        var buffer = GuiBuffer.begin(graphics);
        var pose = GuiBuffer.pose(graphics);
        pose.pushPose();
        if (shownTurns != 0) {
            pose.translate(cx, cy, 0);
            PoseUtil.rotate(pose, Axis.ZP, AtlasTurn.degrees(shownTurns));
            pose.translate(-cx, -cy, 0);
        }
        tileBatch.draw(buffer, pose.last(), GuiBuffer.FULL_BRIGHT);
        pose.popPose();
        // сбросить до disableScissor и до смены цвета шейдера
        GuiBuffer.end(graphics, buffer);
    }

    private void renderStructureMarkers(GuiGraphics graphics, int mouseX, int mouseY, boolean hoverAllowed) {
        if (state == State.HIDING_MARKERS || worldData == null) return;
        var markers = StructureClientStorage.getMarkers(viewedDimension, magic);
        if (markers.isEmpty()) return;

        var alpha = state == State.PLACING_MARKER || state == State.DELETING_MARKER ? 0.5f : 1f;
        Component tooltip = null;
        for (var marker : markers) {
            var texture = marker.texture();
            if (!texture.isVisible(tileToChunkScale)) continue;

            var x = screenX(marker.x(), marker.z());
            var y = screenY(marker.x(), marker.z());
            if (x < getMapLeft() - STRUCTURE_MARKER_MARGIN || x > getMapRight() + STRUCTURE_MARKER_MARGIN) continue;
            if (y < getMapTop() - STRUCTURE_MARKER_MARGIN || y > getMapBottom() + STRUCTURE_MARKER_MARGIN) continue;
            if (!marker.isDiscovered(worldData)) continue;

            var hover = hoverAllowed && marker.name() != null && texture.isHovered(mouseX - x, mouseY - y, tileToChunkScale);
            var brightness = hover ? 0.5f : 1f;
            GuiRender.color(brightness, brightness, brightness, alpha);
            texture.draw(graphics, x, y, tileToChunkScale);
            if (hover) tooltip = marker.name();
        }
        GuiRender.color(1, 1, 1, 1);
        if (tooltip != null) drawTooltip(tooltip);
    }

    /** Метки волшебного атласа: видны, как только разведан чанк старта. В слое пещер не рисуются. */
    private void renderMagicMarkers(GuiGraphics graphics, int mouseX, int mouseY, boolean hoverAllowed) {
        if (state == State.HIDING_MARKERS || worldData == null || viewedDimension == null || CaveLayers.isCaves(viewedDimension)) return;
        var markers = StructureClientStorage.getMagicMarkers(viewedDimension);
        if (markers.isEmpty()) return;

        var alpha = state == State.PLACING_MARKER || state == State.DELETING_MARKER ? 0.5f : 1f;
        Component tooltip = null;
        for (int i = 0, n = markers.size(); i < n; i++) {
            var marker = markers.get(i);
            var x = screenX(marker.x(), marker.z());
            var y = screenY(marker.x(), marker.z());
            if (x < getMapLeft() - MAGIC_MARKER_SIZE || x > getMapRight() + MAGIC_MARKER_SIZE) continue;
            if (y < getMapTop() - MAGIC_MARKER_SIZE || y > getMapBottom() + MAGIC_MARKER_SIZE) continue;
            if (!marker.isVisible(worldData)) continue;

            var left = x - MAGIC_MARKER_HALF;
            var top = y - MAGIC_MARKER_HALF;
            var hover = hoverAllowed && mouseX >= left && mouseY >= top && mouseX < left + MAGIC_MARKER_SIZE && mouseY < top + MAGIC_MARKER_SIZE;
            var brightness = hover ? 0.5f : 1f;
            GuiRender.color(brightness, brightness, brightness, alpha);
            GuiRender.blit(graphics, marker.icon(), left, top, MAGIC_MARKER_SIZE, MAGIC_MARKER_SIZE, 0, 0,
                    MagicMarker.ICON_SIZE, MagicMarker.ICON_SIZE, MagicMarker.ICON_SIZE, MagicMarker.ICON_SIZE);
            if (hover) tooltip = marker.name();
        }
        GuiRender.color(1, 1, 1, 1);
        if (tooltip != null) drawTooltip(tooltip);
    }

    private void renderMarkers(GuiGraphics graphics, @Nullable DimensionMarkersData data,
                               int startX, int startZ, int endX, int endZ,
                               int mouseX, int mouseY, boolean hoverAllowed) {
        if (data == null) return;
        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                var markers = data.getMarkersAtChunk(x, z);
                if (markers == null) continue;
                for (int i = 0; i < markers.size(); i++) {
                    renderMarker(graphics, markers.get(i), mouseX, mouseY, hoverAllowed);
                }
            }
        }
    }

    private void renderMarker(GuiGraphics graphics, Marker marker, int mouseX, int mouseY, boolean hoverAllowed) {
        var type = marker.getMarkerType();
        if (type.shouldHide(state == State.HIDING_MARKERS, scaleClipIndex)) return;
        if (!marker.isVisibleAhead() && markerWorldData != null && !markerWorldData.hasTileAt(marker.getChunkX(), marker.getChunkZ())) return;

        type.calculateMip(ICON_SCALE, mapScale, guiScale);
        var info = type.getRenderInfo(ICON_SCALE, mapScale, marker.getColor());
        type.resetMip();
        if (info.tex == null) return;

        var x = screenX(marker.getX(), marker.getZ());
        var y = screenY(marker.getX(), marker.getZ());
        var dimmed = state == State.PLACING_MARKER || (state == State.DELETING_MARKER && marker.isGlobal());
        if (!type.isTechnical()) {
            if (x <= getMapLeft() || x >= getMapRight() || y <= getMapTop() || y >= getMapBottom()) {
                dimmed = true;
                info.scale(0.8);
            }
            x = Mth.clamp(x, getMapLeft(), getMapRight());
            y = Mth.clamp(y, getMapTop(), getMapBottom());
        }
        x += info.x;
        y += info.y;

        var hover = hoverAllowed && info.width > 0 && info.height > 0
                && type.shouldHover((mouseX - x) / (double) info.width, (mouseY - y) / (double) info.height);
        var brightness = hover ? 0.5f : 1f;
        var alpha = dimmed ? 0.5f : 1f;

        GuiRender.color(brightness, brightness, brightness, alpha);
        info.tex.draw(graphics, x, y, info.width, info.height);
        if (info.accTex != null) {
            setTint(info.color, brightness, alpha);
            info.accTex.draw(graphics, x, y, info.width, info.height);
        }
        GuiRender.color(1, 1, 1, 1);

        if (!hover) return;
        hoveredMarker = marker;
        var label = marker.getLabel();
        if (!label.getString().isEmpty()) drawTooltip(label);
    }

    private void renderPlacingPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        var type = markerFinalizer.getSelectedType();
        type.calculateMip(ICON_SCALE, mapScale, guiScale);
        var info = type.getRenderInfo(ICON_SCALE, mapScale, markerFinalizer.getSelectedColor());
        type.resetMip();
        if (info.tex == null) return;
        GuiRender.color(1, 1, 1, 0.5f);
        info.tex.draw(graphics, mouseX + info.x, mouseY + info.y, info.width, info.height);
        if (info.accTex != null) {
            setTint(info.color, 1, 0.5f);
            info.accTex.draw(graphics, mouseX + info.x, mouseY + info.y, info.width, info.height);
        }
    }

    private void renderPlayer(GuiGraphics graphics, LocalPlayer player) {
        var x = Mth.clamp(screenX(player.getBlockX(), player.getBlockZ()), getMapLeft(), getMapRight());
        var y = Mth.clamp(screenY(player.getBlockX(), player.getBlockZ()), getMapTop(), getMapBottom());
        var rotation = Math.round(player.getYRot() / 360f * PLAYER_ROTATION_STEPS) / PLAYER_ROTATION_STEPS * 360f
                + AtlasTurn.degrees(shownTurns);

        GuiRender.color(1, 1, 1, state == State.PLACING_MARKER ? 0.5f : 1);
        Textures.PLAYER.drawCenteredWithRotation(graphics, x, y,
                (int) Math.round(PLAYER_ICON_WIDTH * ICON_SCALE),
                (int) Math.round(PLAYER_ICON_HEIGHT * ICON_SCALE),
                rotation);
        GuiRender.color(1, 1, 1, 1);
    }

    /** Роза ветров поворачивается вместе с картой: «С» всегда смотрит на север. */
    private void renderCompassRose(GuiGraphics graphics) {
        var rose = Textures.COMPASS_ROSE;
        var x = getMapRight() - COMPASS_ROSE_MARGIN_X - rose.width();
        var y = getMapTop() + COMPASS_ROSE_MARGIN_Y;
        var degrees = roseDegrees();
        if (degrees == 0) {
            rose.draw(graphics, x, y);
            return;
        }
        GuiRender.push(graphics);
        GuiRender.translate(graphics, x + rose.width() / 2f, y + rose.height() / 2f);
        GuiRender.rotate(graphics, degrees);
        GuiRender.translate(graphics, -rose.width() / 2f, -rose.height() / 2f);
        rose.draw(graphics, 0, 0);
        GuiRender.pop(graphics);
    }

    private static void setTint(int rgb, float brightness, float alpha) {
        GuiRender.color(
                ColorUtil.red(rgb) / 255f * brightness,
                ColorUtil.green(rgb) / 255f * brightness,
                ColorUtil.blue(rgb) / 255f * brightness,
                alpha);
    }

    @Override
    protected void onChildClosed(GuiComponent child) {
        if (child == markerFinalizer) removeChild(blinkingIcon);
    }

    @Override
    public void removed() {
        super.removed();
        saveBrowsingPosition();
        dioramaInk.close();
        removeChild(markerFinalizer);
        markerFinalizer.clearLevel();
        switchTo(State.NORMAL);
        dragging = false;
        hasTarget = false;
        player = null;
        viewedDimension = null;
        stack = ItemStack.EMPTY;
        magic = false;
        hoveredMarker = null;
        refreshData();
        markerList.getViewport().removeAllContent();
        dimensionList.getViewport().removeAllContent();
        dimensionBookmarks.clear();
        caveBookmarks.clear();
    }

    private int getMapCenterX() { return getGuiX() + WIDTH / 2; }
    private int getMapCenterY() { return getGuiY() + HEIGHT / 2; }
    private int getMapLeft() { return getGuiX() + MAP_BORDER_WIDTH; }
    private int getMapTop() { return getGuiY() + MAP_BORDER_HEIGHT; }
    private int getMapRight() { return getMapLeft() + MAP_WIDTH; }
    private int getMapBottom() { return getMapTop() + MAP_HEIGHT; }

    private boolean isMouseOverMap(double mx, double my) {
        return mx >= getMapLeft() && mx <= getMapRight() && my >= getMapTop() && my <= getMapBottom();
    }

    private int worldX(double mouseX, double mouseY) {
        var x = AtlasTurn.x(shownTurns, mouseX - getMapCenterX(), mouseY - getMapCenterY());
        return (int) Math.round((x - mapOffsetX) / mapScale);
    }

    private int worldZ(double mouseX, double mouseY) {
        var z = AtlasTurn.z(shownTurns, mouseX - getMapCenterX(), mouseY - getMapCenterY());
        return (int) Math.round((z - mapOffsetY) / mapScale);
    }

    private int screenX(int x, int z) {
        return (int) Math.round(getMapCenterX() + AtlasTurn.u(shownTurns, x * mapScale + mapOffsetX, z * mapScale + mapOffsetY));
    }

    private int screenY(int x, int z) {
        return (int) Math.round(getMapCenterY() + AtlasTurn.w(shownTurns, x * mapScale + mapOffsetX, z * mapScale + mapOffsetY));
    }

    private int getAtlasID() {
        return AtlasItem.getAtlasID(stack);
    }

    private enum State {
        NORMAL,
        HIDING_MARKERS,
        PLACING_MARKER,
        DELETING_MARKER
    }
}

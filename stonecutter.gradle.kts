plugins {
    id("dev.kikugie.stonecutter")
    // все плагины лоадеров грузятся здесь, чтобы узлы делили один classloader
    id("net.neoforged.moddev") version "2.0.148" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.148" apply false
    id("net.fabricmc.fabric-loom-remap") version "1.19.4" apply false
    id("net.fabricmc.fabric-loom") version "1.19.4" apply false
}

stonecutter active "1.21.1-neoforge" /* [SC] DO NOT EDIT */

// В исходниках доступны условия //? if neoforge {, //? if fabric {, //? if >=1.21.2 { и т.п.
stonecutter parameters {
    val name = node.metadata.project
    constants.match(name.substringAfterLast('-'), "neoforge", "fabric", "forge")

    // компаты, у которых на узле задана координата зависимости: //? if curios {, //? if accessories {, //? if trinkets {, //? if diorama {
    val props = java.util.Properties()
    rootDir.resolve("versions/$name/gradle.properties").reader().use(props::load)
    for (compat in listOf("curios", "accessories", "trinkets", "diorama")) {
        constants[compat] = !props.getProperty("${compat}_dependency").isNullOrBlank()
    }

    // 1.20.1: id без фабрик
    val v120 = eval(current.version, "<1.21")
    replacements.string(v120) {
        replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(")
    }
    // сеть 1.20.5+ (StreamCodec, CustomPacketPayload) на 1.20.1 — бэкпорт src/stub/legacy120
    for ((from, to) in listOf(
        "net.minecraft.network.codec." to "net.axolabs.antique_atlas_reborn.network.legacy.",
        "net.minecraft.network.protocol.common.custom.CustomPacketPayload" to "net.axolabs.antique_atlas_reborn.network.legacy.CustomPacketPayload",
        "net.minecraft.network.RegistryFriendlyByteBuf" to "net.axolabs.antique_atlas_reborn.network.legacy.RegistryFriendlyByteBuf",
        "net.minecraft.network.VarInt" to "net.axolabs.antique_atlas_reborn.network.legacy.VarInt",
        "ResourceLocation.STREAM_CODEC" to "net.axolabs.antique_atlas_reborn.network.legacy.ByteBufCodecs.RESOURCE_LOCATION",
        "ResourceKey.streamCodec(" to "net.axolabs.antique_atlas_reborn.network.legacy.ByteBufCodecs.resourceKey(",
        "ComponentSerialization.STREAM_CODEC" to "net.axolabs.antique_atlas_reborn.network.legacy.ByteBufCodecs.COMPONENT",
        "import net.minecraft.network.chat.ComponentSerialization;" to "import net.axolabs.antique_atlas_reborn.network.legacy.ByteBufCodecs;",
    )) {
        replacements.string(v120) {
            replace(from, to)
        }
    }

    // 1.21.2: реестры из RegistryAccess и их элементы
    val lookup = eval(current.version, ">=1.21.2")
    replacements.string(lookup) {
        replace("registryOrThrow(", "lookupOrThrow(")
    }
    replacements.string(lookup) {
        replace(".holders()", ".listElements()")
    }
    // высоты мира: getMaxY() — последний блок, а не за последним
    replacements.string(lookup) {
        replace(".getMinBuildHeight()", ".getMinY()")
    }
    replacements.string(lookup) {
        replace(".getMaxBuildHeight() - 1", ".getMaxY()")
    }

    // 1.21.11: ResourceLocation → Identifier, ResourceKey.location() → identifier() (ctx.identifier() у Curios — не ключ)
    val identifier = eval(current.version, ">=1.21.11")
    replacements.string(identifier) {
        replace("ResourceLocation", "Identifier")
    }
    // RenderType переехал в свой пакет, Util — в net.minecraft.util
    replacements.string(identifier) {
        replace("net.minecraft.client.renderer.RenderType;", "net.minecraft.client.renderer.rendertype.RenderType;")
    }
    replacements.string(identifier) {
        replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
    }

    // 26.1: GUI собирается «экстрактором», ChunkPos — record, хранилище SavedData переименовано
    val v26 = eval(current.version, ">=26.1")
    for ((from, to) in listOf(
        "graphics.drawString(" to "graphics.text(",
        "graphics.drawCenteredString(" to "graphics.centeredText(",
        "renderBlurredBackground(" to "extractBlurredBackground(",
        "ChunkPos.asLong(" to "ChunkPos.pack(",
        ".toLong()" to ".pack()",
        "DimensionDataStorage" to "SavedDataStorage",
        "net.minecraft.client.gui.render.state.GuiElementRenderState" to "net.minecraft.client.renderer.state.gui.GuiElementRenderState",
        // Fabric API 26.x перешёл на имена Mojang
        "client.keybinding.v1.KeyBindingHelper" to "client.keymapping.v1.KeyMappingHelper",
        "KeyBindingHelper::registerKeyBinding" to "KeyMappingHelper::registerKeyMapping",
        "itemgroup.v1.ItemGroupEvents" to "creativetab.v1.CreativeModeTabEvents",
        "ItemGroupEvents.modifyEntriesEvent" to "CreativeModeTabEvents.modifyOutputEvent",
        "ServerWorldEvents" to "ServerLevelEvents",
        "PayloadTypeRegistry.playC2S()" to "PayloadTypeRegistry.serverboundPlay()",
        "PayloadTypeRegistry.playS2C()" to "PayloadTypeRegistry.clientboundPlay()",
        "resources::registerReloader" to "resources::registerReloadListener",
        "resources::addReloaderOrdering" to "resources::addListenerOrdering",
        ".registerReloader(CaveLayerHandler" to ".registerReloadListener(CaveLayerHandler",
        "screenhandler.v1.ExtendedScreenHandlerFactory" to "menu.v1.ExtendedMenuProvider",
        "screenhandler.v1.ExtendedScreenHandlerType" to "menu.v1.ExtendedMenuType",
        "new ExtendedScreenHandlerFactory<" to "new ExtendedMenuProvider<",
        "new ExtendedScreenHandlerType<" to "new ExtendedMenuType<",
        "guiRenderState.submitGuiElement(" to "guiRenderState.addGuiElement(",
    )) {
        replacements.string(v26) {
            replace(from, to)
        }
    }
    // (GuiGraphics — регуляркой: новое имя содержит старое)
    replacements.regex(v26) {
        replace("\\bGuiGraphics\\b", "GuiGraphicsExtractor")
        reverse("\\bGuiGraphicsExtractor\\b", "GuiGraphics")
    }
    // 26.2: экран и скрытие HUD переехали в Minecraft.gui
    val v262 = eval(current.version, ">=26.2")
    replacements.regex(v262) {
        replace("\\b(mc|Minecraft\\.getInstance\\(\\))\\.screen\\b", "$1.gui.screen()")
        reverse("\\b(mc|Minecraft\\.getInstance\\(\\))\\.gui\\.screen\\(\\)", "$1.screen")
    }
    replacements.regex(v262) {
        replace("\\b(mc|minecraft|Minecraft\\.getInstance\\(\\))\\.setScreen\\(", "$1.gui.setScreen(")
        reverse("\\b(mc|minecraft|Minecraft\\.getInstance\\(\\))\\.gui\\.setScreen\\(", "$1.setScreen(")
    }
    replacements.string(v262) {
        replace("mc.options.hideGui", "mc.gui.hud.isHidden()")
    }
    // 26.3: свой GPU-API (renderpearl), у KeyEvent вместо scancode — keycode
    val v263 = eval(current.version, ">=26.3")
    replacements.string(v263) {
        replace("com.mojang.blaze3d.pipeline.RenderPipeline", "com.mojang.renderpearl.api.pipeline.RenderPipeline")
    }
    replacements.string(v263) {
        replace("event.scancode()", "event.keycode()")
    }
    // поля ChunkPos (pos.x / pos.z) стали методами record
    replacements.regex(v26) {
        replace("\\bpos\\.([xz])\\b(?!\\()", "pos.$1()")
        reverse("\\bpos\\.([xz])\\(\\)", "pos.$1")
    }
    replacements.regex(identifier) {
        replace("\\.location\\(\\)", ".identifier()")
        reverse("(?<!ctx)\\.identifier\\(\\)", ".location()")
    }
}

tasks.register("buildAll") {
    group = "build"
    description = "Собирает мод для всех узлов (версий MC и лоадеров) в dist/."
    dependsOn(stonecutter.tree.nodes.map { "${it.project.path}:build" })
}

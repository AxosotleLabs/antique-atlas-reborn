package net.axolabs.antique_atlas_reborn.client.diorama;

//? if >=1.21.6 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

//? if >=26.3 {
/^import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.minecraft.client.renderer.BindGroupLayouts;
^///?} elif >=26.2 {
/^import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import net.minecraft.client.renderer.BindGroupLayouts;
^///?} elif >=26.1 {
/^import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
^///?} else {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
//?}

import static net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn.prefix;

// Свои пайплайны акварели Diorama (1.21.6+, RenderPipeline). Регистрируются на NeoForge событием
// (компилируются при загрузке ресурсов), на Fabric компилируются при первом использовании.
// Шейдеры: diorama_ink_pass (сырая диорама + маска → композиция), diorama_page (композиция × страница).
public final class AtlasShaders {
    // диорама акварелью: полноэкранный треугольник в буфер композиции, униформы — блок InkParams
    public static final RenderPipeline INK = build(ink());
    // композиция на GUI-страницу: умножение, без глубины
    public static final RenderPipeline PAGE_GUI = build(page("diorama_page_gui", false));
    // композиция на страницу книги в руке: умножение, тест глубины без записи
    public static final RenderPipeline PAGE_WORLD = build(page("diorama_page_world", true));


    private AtlasShaders() {
    }

    public static boolean ready() {
        return true;
    }

    public static List<RenderPipeline> pipelines() {
        return List.of(INK, PAGE_GUI, PAGE_WORLD);
    }

    // композиция квадом в мире: Sampler0 — новая композиция, Sampler1 — прошлая (текстуры в TextureManager),
    // Mix и Amount — в цвете вершин, как у PAGE_GUI
    public static RenderType page(String name, ResourceLocation current, ResourceLocation previous) {
        return RenderType.create(name, RenderSetup.builder(PAGE_WORLD)
                .withTexture("Sampler0", current)
                .withTexture("Sampler1", previous)
                .createRenderSetup());
    }

    private static RenderPipeline build(RenderPipeline.Builder builder) {
        //? if >=26.3 {
        /^// 26.3 собирает GLSL под Vulkan: явные location и gl_VertexIndex (см. шейдеры)
        builder.withShaderDefine("ATLAS_RENDERPEARL");
        ^///?}
        return builder.build();
    }

    private static RenderPipeline.Builder ink() {
        //? if >=26.2 {
        /^return RenderPipeline.builder()
                .withLocation(prefix("pipeline/diorama_ink"))
                .withVertexShader(prefix("core/diorama_ink_pass"))
                .withFragmentShader(prefix("core/diorama_ink_pass"))
                .withBindGroupLayout(inkBindings())
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(Optional.empty())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
        ^///?} elif >=26.1 {
        /^return RenderPipeline.builder()
                .withLocation(prefix("pipeline/diorama_ink"))
                .withVertexShader(prefix("core/diorama_ink_pass"))
                .withFragmentShader(prefix("core/diorama_ink_pass"))
                .withSampler("DioramaSampler")
                .withSampler("MaskSampler")
                .withUniform("InkParams", UniformType.UNIFORM_BUFFER)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(Optional.empty())
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        ^///?} else {
        return RenderPipeline.builder()
                .withLocation(prefix("pipeline/diorama_ink"))
                .withVertexShader(prefix("core/diorama_ink_pass"))
                .withFragmentShader(prefix("core/diorama_ink_pass"))
                .withSampler("DioramaSampler")
                .withSampler("MaskSampler")
                .withUniform("InkParams", UniformType.UNIFORM_BUFFER)
                .withoutBlend()
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        //?}
    }

    //? if >=26.3 {
    /^private static BindGroupLayout inkBindings() {
        return BindGroupLayout.builder()
                .withUniform("InkParams", UniformType.UNIFORM_BUFFER)
                .withUniform("DioramaSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                .build();
    }
    ^///?} elif >=26.2 {
    /^private static BindGroupLayout inkBindings() {
        return BindGroupLayout.builder()
                .withUniform("InkParams", UniformType.UNIFORM_BUFFER)
                .withSampler("DioramaSampler")
                .withSampler("MaskSampler")
                .build();
    }
    ^///?}

    // как GUI_TEXTURED, но свои шейдеры, вторая текстура и умножение на то, что уже нарисовано
    private static RenderPipeline.Builder page(String name, boolean depthTest) {
        var builder = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(prefix("pipeline/" + name))
                .withVertexShader(prefix("core/diorama_page"))
                .withFragmentShader(prefix("core/diorama_page"));
        //? if >=26.2 {
        /^builder.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ZERO)))
                .withDepthStencilState(depthTest ? Optional.of(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false)) : Optional.empty());
        ^///?} elif >=26.1 {
        /^builder.withSampler("Sampler1")
                .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO)))
                .withDepthStencilState(depthTest ? Optional.of(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false)) : Optional.empty());
        ^///?} else {
        builder.withSampler("Sampler1")
                .withBlend(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO))
                .withDepthWrite(false)
                .withDepthTestFunction(depthTest ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST);
        //?}
        if (depthTest) builder.withCull(false);
        return builder;
    }
}
*///?} else {
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import static net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn.prefix;

/** Свои core-шейдеры акварели Diorama (до 1.21.6); заполняются при каждой перезагрузке ресурсов ({@link #register}). */
public final class AtlasShaders {
    /** Диорама акварелью: приглушённые тёплые цвета, маска разведанного, затухание к рамке. */
    public static @Nullable ShaderInstance dioramaInk;
    /** Готовая акварель на страницу: кроссфейд прошлой и новой композиции, доля диорамы. */
    public static @Nullable ShaderInstance dioramaBlit;


    private AtlasShaders() {
    }

    public static boolean ready() {
        return dioramaInk != null && dioramaBlit != null;
    }

    /** Вызывается лоадером (RegisterShadersEvent / CoreShaderRegistrationCallback) только на узлах с Diorama. */
    public static void register(ShaderRegistrar registrar) {
        registrar.register(prefix("diorama_ink"), DefaultVertexFormat.POSITION, shader -> dioramaInk = shader);
        registrar.register(prefix("diorama_blit"), DefaultVertexFormat.POSITION_TEX, shader -> dioramaBlit = shader);
    }

    @FunctionalInterface
    public interface ShaderRegistrar {
        void register(ResourceLocation id, VertexFormat format, Consumer<ShaderInstance> onLoad);
    }
}
//?}

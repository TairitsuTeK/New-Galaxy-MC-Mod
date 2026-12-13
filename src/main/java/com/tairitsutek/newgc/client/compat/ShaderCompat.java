package com.tairitsutek.newgc.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.config.NewGalaxyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;
import java.util.Set;

/**
 * Iris / Oculus 光影兼容层。
 *
 * <p>光影包会接管主世界的天空渲染，而 newgc 的星球维度使用
 * {@link net.minecraft.client.renderer.DimensionSpecialEffects.SkyType#NONE}，
 * 原版天空几何体不会被绘制。若不处理，光影的天空着色器不会运行，
 * 同时模组在 {@code AFTER_SKY} 阶段绘制的天空会被 Iris 当成普通几何体，
 * 受到光照、阴影和雾的影响，出现天空变暗、分层、日月重叠等问题。</p>
 *
 * <p>大气天体在检测到光影包启用时，由 {@code MixinLevelRenderer} 在天空阶段
 * 绘制一次原版天空圆盘来触发光影的 {@code gbuffers_skybasic}，并让模组
 * 天空渲染器让出控制权；星球颜色通过生物群系的 {@code sky_color} 以及
 * {@link net.minecraft.client.renderer.DimensionSpecialEffects} 的雾色传给光影。</p>
 *
 * <p>无大气天体则相反：不触发光影天空程序，由模组清理光影天空/云层并绘制
 * 黑底星空、行星贴图和白色太阳；地形仍保留光影着色与方向阴影。没有光影时
 * 所有天体都使用模组自己的天空。</p>
 */
public final class ShaderCompat {

    /**
     * Iris 与 Oculus 都提供 v0 API，只是包名可能不同。
     */
    private static final String[] IRIS_API_CLASSES = {
            "net.irisshaders.iris.api.v0.IrisApi",
            "net.oculus.iris.api.v0.IrisApi"
    };

    /** 光影状态刷新间隔，避免每个天空渲染器都做一次反射调用。 */
    private static final long QUERY_INTERVAL_NANOS = 500_000_000L;

    /**
     * 允许保留光影大气/云层的天体。其余 newgc 维度一律按无大气处理：
     * 不触发光影天空程序，由模组绘制黑底星空、行星贴图和白色太阳；
     * 地形仍由光影渲染，从而保留阳光阴影。
     */
    private static final Set<ResourceKey<Level>> ATMOSPHERIC_LEVELS = Set.of(
            ModDimensions.VENUS_LEVEL_KEY,
            ModDimensions.MARS_LEVEL_KEY,
            ModDimensions.JUPITER_LEVEL_KEY,
            ModDimensions.SATURN_LEVEL_KEY,
            ModDimensions.URANUS_LEVEL_KEY,
            ModDimensions.NEPTUNE_LEVEL_KEY,
            ModDimensions.TITAN_LEVEL_KEY
    );

    private static Method getInstanceMethod;
    private static Method isShaderPackInUseMethod;
    private static boolean reflectionResolved;
    private static boolean irisPresent;
    private static long lastQueryNanos;
    private static boolean shaderPackInUse;

    private ShaderCompat() {
    }

    /**
     * 当前是否应该把天空交给光影渲染。无大气维度始终使用模组自己的天空渲染，
     * 因此这里只对大气天体返回 true。
     */
    public static boolean shouldUseShaderSky() {
        return isNewGalaxyDimension()
                && !isAirlessDimension()
                && NewGalaxyConfig.CLIENT.shaderCompatibleSky.get()
                && isShaderPackInUse();
    }

    /**
     * 无大气天体是否需要由模组接管天空并清空光影天空/云层。
     * <p>
     * 只有在光影启用且配置允许时才接管；没有光影时仍走原版天空，
     * 避免无意义地清空原版天空缓冲。
     */
    public static boolean shouldUseAirlessShaderSky() {
        return NewGalaxyConfig.CLIENT.shaderCompatibleSky.get()
                && NewGalaxyConfig.CLIENT.airlessBlackSky.get()
                && isAirlessDimension()
                && isShaderPackInUse();
    }

    /** 无大气光影天空使用的纯白圆形太阳贴图（不属于原版资源覆盖）。 */
    private static final ResourceLocation AIRLESS_SUN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("newgc", "textures/environment/white_sun.png");

    /**
     * 无大气光影天空使用白色圆盘太阳；其它情况保留原天空渲染器传入的贴图。
     * <p>
     * 这是一个按当前维度动态选择贴图的方法，不能把结果缓存成 static final，
     * 否则从主世界进入星球后会继续沿用旧贴图。
     */
    public static ResourceLocation sunTexture(ResourceLocation fallback) {
        return shouldUseAirlessShaderSky() ? AIRLESS_SUN_TEXTURE : fallback;
    }

    /**
     * 无大气天体在光影下的太阳颜色。
     * <p>
     * 光影天空已经被清空，太阳由模组自己的天空渲染器绘制。这里把它从
     * 轻微偏暖的黄色改成纯白，呈现没有光晕的白色圆盘；大气天体不受影响。
     */
    public static void applyAirlessSunColor(float red, float green, float blue) {
        applyAirlessSunColor(red, green, blue, 1.0F);
    }

    /** 带透明度的太阳颜色重载（用于淡入淡出的太阳）。 */
    public static void applyAirlessSunColor(float red, float green, float blue, float alpha) {
        if (shouldUseAirlessShaderSky()) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        } else {
            RenderSystem.setShaderColor(red, green, blue, alpha);
        }
    }

    /**
     * 当前维度是否应按无大气处理。白名单之外的所有 newgc 维度都返回 true，
     * 包括太空漂流维度和未来新增的天体，避免漏掉云层或大气颜色。
     */
    public static boolean isAirlessDimension() {
        if (!isNewGalaxyDimension()) {
            return false;
        }
        return !ATMOSPHERIC_LEVELS.contains(Minecraft.getInstance().level.dimension());
    }

    /**
     * 当前维度是否为 newgc 的星球维度（包含太空漂流维度）。
     */
    public static boolean isNewGalaxyDimension() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return false;
        }
        return minecraft.level.dimension().equals(ModDimensions.SPACE_LEVEL_KEY)
                || ModDimensions.ALL_LEVEL_KEYS.contains(minecraft.level.dimension());
    }

    /**
     * 光影包是否正在渲染。没有安装 Iris/Oculus 时返回 {@code false}。
     */
    public static boolean isShaderPackInUse() {
        long now = System.nanoTime();
        if (now - lastQueryNanos < QUERY_INTERVAL_NANOS) {
            return shaderPackInUse;
        }
        lastQueryNanos = now;

        if (!reflectionResolved) {
            resolveIrisApi();
        }
        if (!irisPresent) {
            shaderPackInUse = false;
            return false;
        }

        try {
            Object api = getInstanceMethod.invoke(null);
            shaderPackInUse = Boolean.TRUE.equals(isShaderPackInUseMethod.invoke(api));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            // 光影在运行中重载或 API 发生变化时，退回模组天空，避免渲染线程崩溃。
            irisPresent = false;
            shaderPackInUse = false;
        }
        return shaderPackInUse;
    }

    private static void resolveIrisApi() {
        reflectionResolved = true;
        for (String className : IRIS_API_CLASSES) {
            try {
                Class<?> apiClass = Class.forName(className);
                getInstanceMethod = apiClass.getMethod("getInstance");
                isShaderPackInUseMethod = apiClass.getMethod("isShaderPackInUse");
                irisPresent = true;
                return;
            } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
                // 继续尝试下一个可能的 API 包名。
            }
        }
    }
}

package com.tairitsutek.newgc.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

/**
 * 无大气天体的光影天空清理。
 *
 * <p>保留 Iris 的地形着色和阴影，但不让光影绘制大气天空、云和雾：
 * 在 {@code AFTER_SKY}（原版天空/云层之后、地形之前）把颜色与深度缓冲清成
 * 黑色。随后模组自己的星空、行星贴图和白色太阳会在同一阶段绘制；
 * 地形稍后写入深度并覆盖它们，因此不会出现“星星盖在地表上”。</p>
 *
 * <p>这一步只在无大气天体、光影启用且配置允许时执行。大气天体仍使用
 * Complementary 的完整天空、云和大气效果。</p>
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class AirlessSkyController {

    private AirlessSkyController() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        if (!ShaderCompat.shouldUseAirlessShaderSky()) {
            return;
        }

        // 清掉光影刚刚写入的天空/云层颜色，同时把天空深度恢复为远平面。
        // 地形尚未绘制，所以这里不会擦除任何方块或实体。
        RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT,
                Minecraft.ON_OSX);
    }
}

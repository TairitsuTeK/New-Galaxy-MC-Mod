package com.tairitsutek.newgc.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Galacticraft 风格的机器界面绘制工具。
 * <p>
 * 浅灰面板、黑白立体边框、深灰内嵌槽位、电容能量条和进度箭头。
 */
public final class GcGui {

    public static final int PANEL = 0xFFC6C6C6;
    public static final int PANEL_LIGHT = 0xFFFFFFFF;
    public static final int PANEL_MID = 0xFF8B8B8B;
    public static final int PANEL_DARK = 0xFF373737;
    public static final int PANEL_SHADOW = 0xFF6F6F6F;
    public static final int TEXT = 0xFF404040;
    public static final int TEXT_MUTED = 0xFF5A5A5A;

    private GcGui() {
    }

    /** GC 机器界面的浅灰色立体底板。 */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, PANEL_LIGHT);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, PANEL_LIGHT);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, PANEL_SHADOW);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, PANEL_SHADOW);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0xFFD9D9D9);
        g.fill(x + 2, y + 2, x + 3, y + h - 2, 0xFFD9D9D9);
    }

    /** 一个 16×16 物品槽的深灰内嵌背景。 */
    public static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, PANEL_DARK);
        g.fill(x, y, x + 16, y + 16, PANEL_MID);
        g.fill(x, y, x + 16, y + 1, 0xFFA8A8A8);
        g.fill(x, y, x + 1, y + 16, 0xFFA8A8A8);
        g.fill(x, y + 15, x + 16, y + 16, PANEL_SHADOW);
        g.fill(x + 15, y, x + 16, y + 16, PANEL_SHADOW);
    }

    /** 玩家背包 3×9 + 快捷栏槽位。 */
    public static void inventory(GuiGraphics g, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slot(g, x + 8 + col * 18, y + 84 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slot(g, x + 8 + col * 18, y + 142);
        }
    }

    /** GC 风格竖直能量/流体电容条。 */
    public static void capacitor(GuiGraphics g, int x, int y, int w, int h,
                                 int stored, int max, boolean oxygen) {
        int dark = 0xFF1C2E3A;
        int low = oxygen ? 0xFF216B68 : 0xFF1D5270;
        int high = oxygen ? 0xFF9BF4E4 : 0xFF8DEBFF;

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, PANEL_DARK);
        g.fill(x, y, x + w, y + h, 0xFF10181D);
        if (max > 0 && stored > 0) {
            int fill = Math.max(1, Math.min(h - 2, (int) ((long) stored * (h - 2) / max)));
            int top = y + h - 1 - fill;
            for (int i = 0; i < fill; i++) {
                float t = i / (float) Math.max(1, fill - 1);
                int color = lerp(low, high, t);
                g.fill(x + 2, top + i, x + w - 2, top + i + 1, color);
            }
            g.fill(x + 2, top, x + w - 2, top + 1, 0x80FFFFFF);
        }
        for (int i = 1; i < 6; i++) {
            int yy = y + h * i / 6;
            g.fill(x + 1, yy, x + w - 1, yy + 1, 0x4010181D);
        }
        g.fill(x, y, x + w, y + 1, PANEL_SHADOW);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_SHADOW);
        g.fill(x, y, x + 1, y + h, PANEL_SHADOW);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_SHADOW);
    }

    /** 原版熔炉箭头的背景：24×16。 */
    private static final ResourceLocation VANILLA_FURNACE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    /** 原版熔炉白色进度箭头精灵。 */
    private static final ResourceLocation VANILLA_BURN_PROGRESS =
            ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    /** 原版熔炉箭头；固定 24×16，不拉伸，进度用白色箭头覆盖。 */
    public static void arrow(GuiGraphics g, int x, int y, int progress, int max) {
        g.blit(VANILLA_FURNACE, x, y, 79, 35, 24, 16);
        if (max > 0 && progress > 0) {
            int fill = Math.max(1, Math.min(24, (int) ((long) 24 * progress / max)));
            g.enableScissor(x, y, x + fill, y + 16);
            g.blitSprite(VANILLA_BURN_PROGRESS, x, y, 24, 16);
            g.disableScissor();
        }
    }

    private static int lerp(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((from >>> 24) & 0xFF) * (1 - t) + ((to >>> 24) & 0xFF) * t);
        int r = (int) (((from >>> 16) & 0xFF) * (1 - t) + ((to >>> 16) & 0xFF) * t);
        int g = (int) (((from >>> 8) & 0xFF) * (1 - t) + ((to >>> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}

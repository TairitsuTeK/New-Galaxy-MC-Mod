package com.tairitsutek.newgc.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import org.jetbrains.annotations.NotNull;

/** GC 风格的灰色立体按钮。 */
public class ThemeButton extends Button {

    public ThemeButton(Button.Builder builder) {
        super(builder);
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hover = active && isHovered();
        int fill = active ? (hover ? 0xFFD6D6D6 : GcGui.PANEL) : 0xFF9A9A9A;

        g.fill(x, y, x + w, y + h, GcGui.PANEL_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, GcGui.PANEL_LIGHT);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, GcGui.PANEL_LIGHT);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, GcGui.PANEL_SHADOW);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, GcGui.PANEL_SHADOW);

        String text = getMessage().getString();
        int color = active ? GcGui.TEXT : 0xFF777777;
        g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,
                text, x + w / 2, y + (h - 8) / 2, color);
    }
}

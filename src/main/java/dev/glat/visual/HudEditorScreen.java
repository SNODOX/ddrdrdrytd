package dev.glat.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Редактор HUD: перетаскивай элементы мышкой. R - сброс, Esc - сохранить и выйти. */
public class HudEditorScreen extends Screen {
    private int sel = -1;

    public HudEditorScreen() { super(Component.literal("HUD editor")); Hud.editing = true; }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Draw.beginFrame();
        Draw.rect(g, 0, 0, width, height, 0x40000000);
        for (int i = 0; i < HudPos.N; i++) {
            if (HudPos.rw[i] <= 0) continue;
            int x = HudPos.rx[i], y = HudPos.ry[i], w = HudPos.rw[i], h = HudPos.rh[i];
            int c = i == sel ? (Draw.accent(0) | 0xFF000000) : 0xB0FFFFFF;
            Draw.rect(g, x - 1, y - 1, w + 2, 1, c);
            Draw.rect(g, x - 1, y + h, w + 2, 1, c);
            Draw.rect(g, x - 1, y - 1, 1, h + 2, c);
            Draw.rect(g, x + w, y - 1, 1, h + 2, c);
            if (i == sel) Draw.rect(g, x, y, w, h, 0x30FFFFFF);
            Draw.text(g, HudPos.NAMES[i], x, Math.max(0, y - 11), c);
        }
        String hint = "Drag elements   |   R: reset   |   Esc: save";
        Draw.text(g, hint, (width - Draw.width(hint)) / 2, height / 2 - 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        sel = -1;
        for (int i = HudPos.N - 1; i >= 0; i--) {
            if (HudPos.rw[i] <= 0) continue;
            if (e.x() >= HudPos.rx[i] && e.x() <= HudPos.rx[i] + HudPos.rw[i]
                    && e.y() >= HudPos.ry[i] && e.y() <= HudPos.ry[i] + HudPos.rh[i]) { sel = i; return true; }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (sel >= 0) { HudPos.move(sel, dx, dy); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == 82) { HudPos.reset(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void removed() { Hud.editing = false; HudPos.save(); Configs.save(Configs.active); super.removed(); }
}

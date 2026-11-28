package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Выбор языка: Русский / English / Українська (показывается при первом запуске). */
public class NanoLanguageScreen extends Screen {
    private static final String[] NAMES = {"Русский", "English", "Українська"};
    private static final int[] CODES = {1, 0, 2};
    private final Screen next;

    public NanoLanguageScreen(Screen next) { super(Component.literal("NANO VISUAL")); this.next = next; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    private int by(int i) { return height / 2 - 6 + i * 30; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Space.background(g, width, height);
        int s = Math.max(2, Math.min(4, width / 200));
        Pixel.draw(g, "NANO VISUAL", (width - Pixel.width("NANO VISUAL", s)) / 2, Math.max(8, height / 2 - 90), s);
        String[] t = {"Выберите язык", "Choose your language", "Оберіть мову"};
        for (int i = 0; i < 3; i++)
            Draw.text(g, t[i], (width - Draw.width(t[i])) / 2, height / 2 - 52 + i * 12, i == 1 ? 0xFFFFFFFF : 0xFF9AA0E0);
        for (int i = 0; i < 3; i++) {
            int x = width / 2 - 90, y = by(i);
            Space.button(g, x, y, 180, 24, NAMES[i], mx >= x && mx <= x + 180 && my >= y && my < y + 24);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        for (int i = 0; i < 3; i++) {
            int x = width / 2 - 90, y = by(i);
            if (e.x() >= x && e.x() <= x + 180 && e.y() >= y && e.y() < y + 24) {
                L.set(CODES[i]);
                Minecraft.getInstance().setScreen(next);
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }
}

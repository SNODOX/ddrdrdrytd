package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Космическое главное меню. Кнопка "Classic menu" открывает обычное меню Minecraft. */
public class NanoTitleScreen extends Screen {
    private static final String[] ITEMS = {"Singleplayer", "Multiplayer", "Options", "Nano Menu", "Language", "Classic menu", "Quit"};

    public NanoTitleScreen() { super(Component.literal("NANO VISUAL")); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    private int s() { return Math.max(2, Math.min(5, width / 160)); }
    private int logoY() { return Math.max(10, height / 8); }
    private int y0() { return logoY() + 7 * s() + 34; }
    private int step() { return Math.max(20, Math.min(24, (height - y0() - 24) / ITEMS.length)); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Space.background(g, width, height);
        int s = s();
        Pixel.draw(g, "NANO VISUAL", (width - Pixel.width("NANO VISUAL", s)) / 2, logoY(), s);
        String sub = "Minecraft 26.3   |   " + L.tr("Space client");
        Draw.text(g, sub, (width - Draw.width(sub)) / 2, logoY() + 7 * s + 10, 0xFF9AA0E0);
        for (int i = 0; i < ITEMS.length; i++) {
            int x = width / 2 - 100, y = y0() + i * step();
            Space.button(g, x, y, 200, step() - 4, ITEMS[i], mx >= x && mx <= x + 200 && my >= y && my < y + step() - 4);
        }
        Draw.text(g, "Nano Visual 1.0  |  Fabric", 6, height - 12, 0xFF6A70B0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < ITEMS.length; i++) {
            int x = width / 2 - 100, y = y0() + i * step();
            if (e.x() < x || e.x() > x + 200 || e.y() < y || e.y() >= y + step() - 4) continue;
            switch (i) {
                case 0 -> mc.setScreen(new SelectWorldScreen(this));
                case 1 -> mc.setScreen(new JoinMultiplayerScreen(this));
                case 2 -> mc.setScreen(new OptionsScreen(this, mc.options));
                case 3 -> mc.setScreen(new MenuScreen());
                case 4 -> mc.setScreen(new NanoLanguageScreen(new NanoTitleScreen()));
                case 5 -> { NanoScreens.allowVanilla = true; mc.setScreen(new TitleScreen()); }
                default -> mc.stop();
            }
            return true;
        }
        return super.mouseClicked(e, dbl);
    }
}

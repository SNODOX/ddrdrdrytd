package dev.glat.visual;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Подмена ванильного главного меню на космическое (и окно выбора языка при первом запуске). */
public final class NanoScreens {
    public static boolean allowVanilla;
    public static boolean enabled = true;
    private NanoScreens() {}

    public static Screen replace(Screen s) {
        if (!(s instanceof TitleScreen)) return s;
        if (allowVanilla) { allowVanilla = false; return s; }
        if (!enabled) return s;
        NanoTitleScreen t = new NanoTitleScreen();
        return L.chosen() ? t : new NanoLanguageScreen(t);
    }
}

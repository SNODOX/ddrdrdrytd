package dev.glat.visual;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Бинды: по клавише включается/выключается модуль NANO VISUAL (по умолчанию не назначены) и зум на C. */
public final class Keybinds {
    private static final KeyMapping[] TOGGLES = new KeyMapping[Mod.ALL.size()];
    private static KeyMapping zoomKey;
    private Keybinds() {}

    public static void register() {
        for (int i = 0; i < TOGGLES.length; i++)
            TOGGLES[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.glatvisual.toggle." + Mod.ALL.get(i).id(),
                    InputConstants.Type.KEYSYM, -1, KeyMapping.Category.MISC));
        zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.glatvisual.zoom",
                InputConstants.Type.KEYSYM, 67 /* C */, KeyMapping.Category.MISC));
    }

    /** Назначенная клавиша модуля ("" если не назначена). */
    public static String label(Mod m) {
        int i = Mod.ALL.indexOf(m);
        if (i < 0 || TOGGLES[i] == null || TOGGLES[i].isUnbound()) return "";
        return TOGGLES[i].getTranslatedKeyMessage().getString();
    }

    public static String zoomLabel() {
        return (zoomKey == null || zoomKey.isUnbound()) ? "" : zoomKey.getTranslatedKeyMessage().getString();
    }

    public static void tick(Minecraft mc) {
        for (int i = 0; i < TOGGLES.length; i++) {
            while (TOGGLES[i].consumeClick()) {
                Mod m = Mod.ALL.get(i);
                m.enabled = !m.enabled;
                if (mc.player != null)
                    mc.player.displayClientMessage(Component.literal("NANO: " + m.name + (m.enabled ? " ON" : " OFF")), true);
            }
        }
        Zoom.target = (Mod.ZOOM.enabled && zoomKey.isDown() && mc.screen == null) ? Settings.zoom : 1f;
    }
}

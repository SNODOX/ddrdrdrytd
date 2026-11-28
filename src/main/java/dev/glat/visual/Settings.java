package dev.glat.visual;

import net.minecraft.client.Minecraft;

public final class Settings {
    public static int radarRadius = 46;
    public static float radarRange = 48f;
    public static boolean rainbow = false;
    public static boolean radarMobs = true;
    public static boolean performance = false;   // меньше обновлений, без анимаций
    public static float glowRange = 64f;
    public static float zoom = 4f;
    public static int clickDelay = 2;   // тиков между кликами кнопок
    public static boolean partHit = true, partTrail = false;
    public static int partType = 1;

    public static final String[] PRESETS = {"Default", "FunTime", "ReallyWorld", "HolyWorld"};
    private static final int[][] COLORS = {
            {0xFF5CE1FF, 0xFFB26BFF},
            {0xFFFF8A30, 0xFFFFC040},
            {0xFF3FA9FF, 0xFF7F6BFF},
            {0xFFFFD34D, 0xFFFFF1A8}};
    public static int preset = 0;
    public static boolean autoPreset = true;

    public static int[] colors() { return COLORS[preset]; }

    public static void detect(Minecraft mc) {
        var s = mc.getCurrentServer();
        if (s == null) { preset = 0; return; }
        String ip = s.ip.toLowerCase();
        if (ip.contains("funtime")) preset = 1;
        else if (ip.contains("reallyworld")) preset = 2;
        else if (ip.contains("holyworld")) preset = 3;
        else preset = 0;
    }
    private Settings() {}
}

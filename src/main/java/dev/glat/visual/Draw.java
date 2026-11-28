package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;

/** Весь рендер собран здесь. Кэши: время кадра, ширины строк круга, точки колец. */
public final class Draw {
    private Draw() {}

    private static long frameMs;
    public static void beginFrame() { frameMs = System.currentTimeMillis(); }
    public static long now() { return frameMs; }

    public static int accent(int offset) {
        if (Settings.performance) return lerp(Settings.colors()[0], Settings.colors()[1], (offset % 100) / 100f);
        if (Settings.rainbow && Settings.preset == 0) {
            float h = ((frameMs / 18 + offset * 3L) % 360) / 360f;
            return Color.HSBtoRGB(h, 0.55f, 1f) | 0xFF000000;
        }
        double t = (Math.sin((frameMs / 400.0) + offset * 0.08) + 1) / 2;
        return lerp(Settings.colors()[0], Settings.colors()[1], (float) t);
    }

    public static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + h, c); }

    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x + 1, y, x + w - 1, y + h, c);
        g.fill(x, y + 1, x + w, y + h - 1, c);
    }

    public static void text(GuiGraphicsExtractor g, String s, int x, int y, int c) {
        g.text(Minecraft.getInstance().font, L.tr(s), x, y, c, true);
    }

    public static int width(String s) { return Minecraft.getInstance().font.width(L.tr(s)); }

    public static void gradText(GuiGraphicsExtractor g, String s, int x, int y) {
        s = L.tr(s);
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            text(g, ch, cx, y, accent(i * 12));
            cx += width(ch);
        }
    }

    // ---- кэш круга ----
    private static int fillR = -1;
    private static int[] halfW;

    public static void circleFill(GuiGraphicsExtractor g, int cx, int cy, int r, int c) {
        if (r != fillR) {
            fillR = r; halfW = new int[2 * r + 1];
            for (int dy = -r; dy <= r; dy++) halfW[dy + r] = (int) Math.sqrt((double) r * r - (double) dy * dy);
        }
        for (int dy = -r; dy <= r; dy++) {
            int w = halfW[dy + r];
            g.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, c);
        }
    }

    private static final int[] ringR = {-1, -1};
    private static final int[][] ringX = new int[2][], ringY = new int[2][];

    public static void circleRing(GuiGraphicsExtractor g, int cx, int cy, int r, int c, int slot) {
        if (ringR[slot] != r) {
            ringR[slot] = r;
            int n = 180;
            ringX[slot] = new int[n]; ringY[slot] = new int[n];
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(i * 2);
                ringX[slot][i] = (int) Math.round(Math.cos(a) * r);
                ringY[slot][i] = (int) Math.round(Math.sin(a) * r);
            }
        }
        int[] xs = ringX[slot], ys = ringY[slot];
        for (int i = 0; i < xs.length; i++) g.fill(cx + xs[i], cy + ys[i], cx + xs[i] + 1, cy + ys[i] + 1, c);
    }

    public static void item(GuiGraphicsExtractor g, ItemStack s, int x, int y) { g.item(s, x, y); }
}

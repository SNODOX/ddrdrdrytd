package dev.glat.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Random;

/** Космический фон: градиент, мерцающие звёзды, планеты, падающая звезда; экран загрузки; кнопки. */
public final class Space {
    private static final int N = 180;
    private static final float[] sx = new float[N], sy = new float[N], sp = new float[N];
    private static final int[] sz = new int[N], sc = new int[N];
    static {
        Random r = new Random(7);
        for (int i = 0; i < N; i++) {
            sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); sp[i] = r.nextFloat() * 6.28f;
            sz[i] = r.nextInt(10) == 0 ? 2 : 1;
            int k = r.nextInt(6);
            sc[i] = k == 0 ? 0xB8C8FF : k == 1 ? 0xFFD6F5 : 0xFFFFFF;
        }
    }
    private Space() {}

    public static void background(GuiGraphicsExtractor g, int w, int h) {
        Draw.beginFrame();
        long t = Draw.now();
        int strips = 48;
        for (int i = 0; i < strips; i++) {
            int y0 = i * h / strips, y1 = (i + 1) * h / strips;
            Draw.rect(g, 0, y0, w, y1 - y0, Draw.lerp(0xFF03041A, 0xFF170C3C, i / (float) (strips - 1)));
        }
        for (int i = 0; i < N; i++) {
            float b = 0.55f + 0.45f * (float) Math.sin(t * 0.002 + sp[i]);
            int a = (int) (80 + 175 * b);
            Draw.rect(g, (int) (sx[i] * w), (int) (sy[i] * h), sz[i], sz[i], (a << 24) | sc[i]);
        }
        int pr = Math.max(14, Math.min(48, Math.min(w, h) / 7));
        planet(g, (int) (w * 0.78), (int) (h * 0.30), pr, 0xFF2A3AA0, 0xFFFFFF, true);
        planet(g, (int) (w * 0.12), (int) (h * 0.74), Math.max(10, pr / 3), 0xFF7A2FA0, 0xFFD0A0FF, false);
        shooting(g, w, h, t);
    }

    private static void planet(GuiGraphicsExtractor g, int cx, int cy, int r, int base, int hi, boolean ring) {
        if (ring) ringPart(g, cx, cy, r, true);
        disc(g, cx, cy, r, base);
        disc(g, cx - (int) (r * 0.3), cy - (int) (r * 0.3), (int) (r * 0.5), 0x70000000 | (hi & 0xFFFFFF));
        if (ring) ringPart(g, cx, cy, r, false);
    }

    private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int c) {
        for (int dy = -r; dy <= r; dy++) {
            int hw = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, c);
        }
    }

    private static void ringPart(GuiGraphicsExtractor g, int cx, int cy, int r, boolean back) {
        double rx = r * 1.8, ry = r * 0.35;
        for (int a = 0; a < 180; a += 2) {
            double ang = Math.toRadians(a + (back ? 180 : 0));
            Draw.rect(g, (int) (cx + Math.cos(ang) * rx), (int) (cy + Math.sin(ang) * ry), 2, 1, 0xB0C9B8FF);
        }
    }

    private static void shooting(GuiGraphicsExtractor g, int w, int h, long t) {
        double phase = (t % 7000) / 7000.0;
        if (phase > 0.1) return;
        double p = phase / 0.1;
        int hx = (int) (w * (0.05 + 0.6 * p)), hy = (int) (h * (0.05 + 0.3 * p));
        for (int k = 0; k < 10; k++)
            Draw.rect(g, hx - k * 3, hy - k, 2, 1, ((int) (220 * (1 - k / 10f)) << 24) | 0xFFFFFF);
    }

    /** Экран загрузки Minecraft. Без шрифтов игры (пиксельный шрифт + фигуры). */
    public static void loading(GuiGraphicsExtractor g, int w, int h) {
        background(g, w, h);
        long t = Draw.now();
        int s = Math.max(2, Math.min(6, w / 130));
        int lw = Pixel.width("NANO VISUAL", s), lx = (w - lw) / 2, ly = (int) (h * 0.36);
        Pixel.draw(g, "NANO VISUAL", lx, ly, s);

        double ang = t * 0.002;
        int ox = w / 2 + (int) (Math.cos(ang) * (lw / 2 + 16)), oy = ly + 3 * s + (int) (Math.sin(ang) * (5 * s));
        Draw.rect(g, ox - 2, oy - 2, 5, 5, 0xFFFFFFFF);
        Draw.rect(g, ox - 1, oy - 1, 3, 3, Draw.accent(0));

        int bw = Math.min(180, w / 2), bx = (w - bw) / 2, by = ly + 7 * s + 22;
        Draw.rect(g, bx, by, bw, 4, 0xFF1B1E44);
        float ph = (t % 1400) / 1400f;
        int seg = bw / 4, x0 = bx + (int) ((bw + seg) * ph) - seg;
        int a = Math.max(bx, x0), b = Math.min(bx + bw, x0 + seg);
        if (b > a) Draw.rect(g, a, by, b - a, 4, Draw.accent(20));
        Pixel.draw(g, "LOADING", (w - Pixel.width("LOADING", 2)) / 2, by + 12, 2);
    }

    public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover) {
        Draw.round(g, x, y, w, h, hover ? 0xE0222766 : 0xC0151838);
        Draw.rect(g, x, y + 2, 2, h - 4, hover ? Draw.accent(0) : 0xFF3A3F7A);
        String s = L.tr(label);
        Draw.text(g, s, x + (w - Draw.width(s)) / 2, y + (h - 8) / 2, hover ? 0xFFFFFFFF : 0xFFC8CCFF);
    }
}

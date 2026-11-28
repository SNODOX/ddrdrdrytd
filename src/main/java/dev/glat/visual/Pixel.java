package dev.glat.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.Map;

/** Свой пиксельный шрифт (без ресурсов): работает даже на экране загрузки, когда шрифты игры ещё не готовы. */
public final class Pixel {
    private static final Map<Character, String[]> G = new HashMap<>();
    static {
        G.put('N', new String[]{"10001", "11001", "10101", "10011", "10001", "10001", "10001"});
        G.put('A', new String[]{"01110", "10001", "10001", "11111", "10001", "10001", "10001"});
        G.put('O', new String[]{"01110", "10001", "10001", "10001", "10001", "10001", "01110"});
        G.put('V', new String[]{"10001", "10001", "10001", "10001", "10001", "01010", "00100"});
        G.put('I', new String[]{"01110", "00100", "00100", "00100", "00100", "00100", "01110"});
        G.put('S', new String[]{"01111", "10000", "10000", "01110", "00001", "00001", "11110"});
        G.put('U', new String[]{"10001", "10001", "10001", "10001", "10001", "10001", "01110"});
        G.put('L', new String[]{"10000", "10000", "10000", "10000", "10000", "10000", "11111"});
        G.put('D', new String[]{"11110", "10001", "10001", "10001", "10001", "10001", "11110"});
        G.put('G', new String[]{"01110", "10001", "10000", "10111", "10001", "10001", "01111"});
    }
    private Pixel() {}

    public static int width(String s, int scale) { return Math.max(0, s.length() * 6 * scale - scale); }

    public static void draw(GuiGraphicsExtractor g, String s, int x, int y, int scale) {
        for (int i = 0; i < s.length(); i++) {
            String[] rows = G.get(s.charAt(i));
            int gx = x + i * 6 * scale;
            if (rows == null) continue;
            int col = Draw.accent(i * 25);
            for (int r = 0; r < 7; r++)
                for (int c = 0; c < 5; c++)
                    if (rows[r].charAt(c) == '1') Draw.rect(g, gx + c * scale, y + r * scale, scale, scale, col);
        }
    }
}

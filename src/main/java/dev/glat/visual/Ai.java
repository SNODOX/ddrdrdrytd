package dev.glat.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Быстрый доступ к Gemini из чата: "!ai вопрос" (в чат сервера не уходит), ответ на HUD слева снизу. */
public final class Ai {
    private static final int WRAP = 210;
    private static final ArrayList<String> lines = new ArrayList<>();
    private static final List<String> SAMPLE = List.of("Здесь появится ответ Gemini на твой", "вопрос из чата (!ai вопрос).");
    private static int seenVersion = -1;
    private static String question = "";
    private static long shownUntil;
    private Ai() {}

    public static void ask(String q) {
        q = q.trim();
        if (q.isEmpty()) return;
        question = q.length() > 44 ? q.substring(0, 44) + "..." : q;
        shownUntil = System.currentTimeMillis() + 30000;
        Gemini.ask(q);
    }

    private static void rewrap(String text) {
        if (text.length() > 600) text = text.substring(0, 600) + "...";
        lines.clear();
        StringBuilder cur = new StringBuilder();
        for (String w : text.replace('\n', ' ').split(" ")) {
            if (w.isEmpty()) continue;
            if (cur.length() > 0 && Draw.width(cur + " " + w) > WRAP) { lines.add(cur.toString()); cur.setLength(0); }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        if (cur.length() > 0) lines.add(cur.toString());
    }

    public static void render(GuiGraphicsExtractor g, int sh) {
        long now = System.currentTimeMillis();
        boolean ed = Hud.editing;
        if (!ed && now >= shownUntil) return;
        if (seenVersion != Gemini.version) { seenVersion = Gemini.version; rewrap(Gemini.reply); if (!ed) shownUntil = now + 25000; }
        List<String> L = (ed && now >= shownUntil) ? SAMPLE : lines;
        int n = Math.min(L.size(), 9);
        if (n == 0) return;
        int h = 18 + n * 11, w = WRAP + 14;
        int x = 6 + HudPos.dx[HudPos.AI], y = sh - h - 6 + HudPos.dy[HudPos.AI];
        Draw.round(g, x, y, w, h, 0xC00A0C1F);
        Draw.rect(g, x + 1, y, w - 2, 1, Draw.accent(0));
        Draw.text(g, "GEMINI", x + 6, y + 4, Draw.accent(10));
        Draw.text(g, question, x + 6 + Draw.width("GEMINI  "), y + 4, 0xFF777788);
        for (int i = 0; i < n; i++) Draw.text(g, L.get(i), x + 6, y + 18 + i * 11, 0xFFE6E6F0);
        HudPos.rec(HudPos.AI, x, y, w, h);
    }
}

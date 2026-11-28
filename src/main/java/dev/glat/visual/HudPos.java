package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;

/** Смещения элементов HUD (редактор) и последние нарисованные прямоугольники. */
public final class HudPos {
    public static final int WATERMARK = 0, RADAR = 1, EVENTS = 2, COORDS = 3, POTIONS = 4, ARMOR = 5, TOTEMS = 6,
            TARGET = 7, AI = 8, COOLDOWNS = 9, STATS = 10, COMBO = 11, N = 12;
    public static final String[] NAMES = {"Watermark", "Radar", "Events", "Coordinates", "Potions", "Armor", "Totems",
            "Target", "Gemini", "Cooldowns", "Stats", "Combo"};
    public static final int[] dx = new int[N], dy = new int[N];
    private static final double[] fx = new double[N], fy = new double[N];
    public static final int[] rx = new int[N], ry = new int[N], rw = new int[N], rh = new int[N];
    private HudPos() {}

    public static void rec(int id, int x, int y, int w, int h) { rx[id] = x; ry[id] = y; rw[id] = w; rh[id] = h; }

    public static void move(int id, double ddx, double ddy) {
        fx[id] += ddx; fy[id] += ddy;
        dx[id] = (int) Math.round(fx[id]); dy[id] = (int) Math.round(fy[id]);
    }

    public static void set(int id, int x, int y) { fx[id] = dx[id] = x; fy[id] = dy[id] = y; }

    public static void reset() {
        for (int i = 0; i < N; i++) { fx[i] = fy[i] = 0; dx[i] = dy[i] = 0; }
        save();
    }

    public static JsonObject toJson() {
        JsonObject o = new JsonObject();
        for (int i = 0; i < N; i++) { JsonArray a = new JsonArray(); a.add(dx[i]); a.add(dy[i]); o.add(NAMES[i], a); }
        return o;
    }

    public static void fromJson(JsonObject o) {
        for (int i = 0; i < N; i++) {
            if (!o.has(NAMES[i])) continue;
            JsonArray a = o.getAsJsonArray(NAMES[i]);
            fx[i] = dx[i] = a.get(0).getAsInt();
            fy[i] = dy[i] = a.get(1).getAsInt();
        }
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-hud.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (int i = 0; i < N; i++) {
                if (!o.has(NAMES[i])) continue;
                JsonArray a = o.getAsJsonArray(NAMES[i]);
                fx[i] = dx[i] = a.get(0).getAsInt();
                fy[i] = dy[i] = a.get(1).getAsInt();
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            for (int i = 0; i < N; i++) { JsonArray a = new JsonArray(); a.add(dx[i]); a.add(dy[i]); o.add(NAMES[i], a); }
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(o));
        } catch (Exception ignored) { }
    }
}

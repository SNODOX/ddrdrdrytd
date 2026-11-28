package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Сохранение и загрузка настроек: состояние модулей, Settings и положение HUD.
 * Текущий конфиг: config/glatvisual-config.json (автосохранение при закрытии меню и выходе из игры).
 * Профили: config/glatvisual-profiles/<имя>.json. API-ключ Gemini, цены, события и метки в профили НЕ входят.
 */
public final class Config {
    private Config() {}

    private static Path mainFile() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-config.json"); }
    private static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-profiles"); }

    public static String sanitize(String name) {
        if (name == null) return "";
        String s = name.trim().replaceAll("[^A-Za-z0-9_-]", "");
        return s.length() > 24 ? s.substring(0, 24) : s;
    }

    public static JsonObject snapshot() {
        JsonObject o = new JsonObject();
        JsonObject mods = new JsonObject();
        for (Mod m : Mod.ALL) mods.addProperty(m.id(), m.enabled);
        o.add("modules", mods);

        JsonObject s = new JsonObject();
        s.addProperty("radarRadius", Settings.radarRadius);
        s.addProperty("radarRange", Settings.radarRange);
        s.addProperty("rainbow", Settings.rainbow);
        s.addProperty("radarMobs", Settings.radarMobs);
        s.addProperty("performance", Settings.performance);
        s.addProperty("preset", Settings.preset);
        s.addProperty("autoPreset", Settings.autoPreset);
        s.addProperty("partHit", Settings.partHit);
        s.addProperty("partTrail", Settings.partTrail);
        s.addProperty("partType", Settings.partType);
        s.addProperty("clickDelay", Settings.clickDelay);
        s.addProperty("zoom", Settings.zoom);
        s.addProperty("glowRange", Settings.glowRange);
        o.add("settings", s);
        o.add("hud", HudPos.toJson());
        return o;
    }

    private static int i(JsonObject s, String k, int def, int min, int max) {
        return s.has(k) ? Math.max(min, Math.min(max, s.get(k).getAsInt())) : def;
    }
    private static float f(JsonObject s, String k, float def, float min, float max) {
        return s.has(k) ? Math.max(min, Math.min(max, s.get(k).getAsFloat())) : def;
    }
    private static boolean b(JsonObject s, String k, boolean def) { return s.has(k) ? s.get(k).getAsBoolean() : def; }

    public static void apply(JsonObject o) {
        if (o.has("modules")) {
            JsonObject mods = o.getAsJsonObject("modules");
            for (Mod m : Mod.ALL) if (mods.has(m.id())) m.enabled = mods.get(m.id()).getAsBoolean();
        }
        if (o.has("settings")) {
            JsonObject s = o.getAsJsonObject("settings");
            Settings.radarRadius = i(s, "radarRadius", Settings.radarRadius, 25, 80);
            Settings.radarRange = f(s, "radarRange", Settings.radarRange, 16, 128);
            Settings.rainbow = b(s, "rainbow", Settings.rainbow);
            Settings.radarMobs = b(s, "radarMobs", Settings.radarMobs);
            Settings.performance = b(s, "performance", Settings.performance);
            Settings.preset = i(s, "preset", Settings.preset, 0, Settings.PRESETS.length - 1);
            Settings.autoPreset = b(s, "autoPreset", Settings.autoPreset);
            Settings.partHit = b(s, "partHit", Settings.partHit);
            Settings.partTrail = b(s, "partTrail", Settings.partTrail);
            Settings.partType = i(s, "partType", Settings.partType, 0, Particles.NAMES.length - 1);
            Settings.clickDelay = i(s, "clickDelay", Settings.clickDelay, 1, 10);
            Settings.zoom = f(s, "zoom", Settings.zoom, 1.5f, 10f);
            Settings.glowRange = f(s, "glowRange", Settings.glowRange, 16, 128);
        }
        if (o.has("hud")) HudPos.fromJson(o.getAsJsonObject("hud"));
    }

    private static String pretty(JsonObject o) { return new GsonBuilder().setPrettyPrinting().create().toJson(o); }

    // ---- текущий конфиг ----
    public static void saveMain() {
        try { Files.writeString(mainFile(), pretty(snapshot())); } catch (Exception ignored) { }
    }

    public static void loadMain() {
        try {
            if (Files.exists(mainFile())) apply(JsonParser.parseString(Files.readString(mainFile())).getAsJsonObject());
        } catch (Exception ignored) { }
    }

    // ---- профили ----
    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try {
            if (!Files.isDirectory(dir())) return out;
            try (Stream<Path> st = Files.list(dir())) {
                st.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                        .map(n -> n.substring(0, n.length() - 5)).sorted().forEach(out::add);
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static boolean save(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve(name + ".json"), pretty(snapshot()));
            saveMain();
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean load(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        try {
            Path p = dir().resolve(name + ".json");
            if (!Files.exists(p)) return false;
            apply(JsonParser.parseString(Files.readString(p)).getAsJsonObject());
            saveMain();
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean delete(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        try { return Files.deleteIfExists(dir().resolve(name + ".json")); } catch (Exception e) { return false; }
    }
}

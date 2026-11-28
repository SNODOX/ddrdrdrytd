package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Профили настроек: модули (вкл/выкл), Settings и положение HUD.
 * Папка: config/glatvisual/profiles/<имя>.json. Активный профиль автосохраняется при закрытии меню и выходе из игры.
 * Чат: !cfg save|load|delete <имя>, !cfg list.
 */
public final class Configs {
    public static String active = "default";
    private Configs() {}

    private static Path root() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual"); }
    private static Path dir() {
        Path d = root().resolve("profiles");
        try { Files.createDirectories(d); } catch (Exception ignored) { }
        return d;
    }

    public static String clean(String n) {
        n = n.trim().replaceAll("[^\\p{L}\\p{N}_-]+", "_");
        if (n.length() > 24) n = n.substring(0, 24);
        return n;
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir())) {
            s.forEach(p -> {
                String f = p.getFileName().toString();
                if (f.endsWith(".json")) out.add(f.substring(0, f.length() - 5));
            });
        } catch (Exception ignored) { }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static String nextName() {
        List<String> l = list();
        for (int i = 1; ; i++) if (!l.contains("cfg" + i)) return "cfg" + i;
    }

    public static boolean save(String name) {
        name = clean(name);
        if (name.isEmpty()) return false;
        try {
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();
            for (Mod m : Mod.ALL) mods.addProperty(m.id(), m.enabled);
            root.add("modules", mods);

            JsonObject s = new JsonObject();
            s.addProperty("radarRadius", Settings.radarRadius);
            s.addProperty("radarRange", Settings.radarRange);
            s.addProperty("rainbow", Settings.rainbow);
            s.addProperty("radarMobs", Settings.radarMobs);
            s.addProperty("performance", Settings.performance);
            s.addProperty("glowRange", Settings.glowRange);
            s.addProperty("zoom", Settings.zoom);
            s.addProperty("partHit", Settings.partHit);
            s.addProperty("partTrail", Settings.partTrail);
            s.addProperty("partType", Settings.partType);
            s.addProperty("clickDelay", Settings.clickDelay);
            s.addProperty("preset", Settings.preset);
            s.addProperty("autoPreset", Settings.autoPreset);
            root.add("settings", s);

            JsonObject hud = new JsonObject();
            for (int i = 0; i < HudPos.N; i++) { JsonArray a = new JsonArray(); a.add(HudPos.dx[i]); a.add(HudPos.dy[i]); hud.add(HudPos.NAMES[i], a); }
            root.add("hud", hud);

            Files.writeString(dir().resolve(name + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(root));
            active = name;
            Files.writeString(root().resolve("active.txt"), name);
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean load(String name) {
        name = clean(name);
        Path f = dir().resolve(name + ".json");
        if (name.isEmpty() || !Files.exists(f)) return false;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if (root.has("modules")) {
                JsonObject mods = root.getAsJsonObject("modules");
                for (Mod m : Mod.ALL) if (mods.has(m.id())) m.enabled = mods.get(m.id()).getAsBoolean();
            }
            if (root.has("settings")) {
                JsonObject s = root.getAsJsonObject("settings");
                if (s.has("radarRadius")) Settings.radarRadius = Math.max(25, Math.min(80, s.get("radarRadius").getAsInt()));
                if (s.has("radarRange")) Settings.radarRange = Math.max(16f, Math.min(128f, s.get("radarRange").getAsFloat()));
                if (s.has("rainbow")) Settings.rainbow = s.get("rainbow").getAsBoolean();
                if (s.has("radarMobs")) Settings.radarMobs = s.get("radarMobs").getAsBoolean();
                if (s.has("performance")) Settings.performance = s.get("performance").getAsBoolean();
                if (s.has("glowRange")) Settings.glowRange = s.get("glowRange").getAsFloat();
                if (s.has("zoom")) Settings.zoom = Math.max(1.5f, Math.min(10f, s.get("zoom").getAsFloat()));
                if (s.has("partHit")) Settings.partHit = s.get("partHit").getAsBoolean();
                if (s.has("partTrail")) Settings.partTrail = s.get("partTrail").getAsBoolean();
                if (s.has("partType")) Settings.partType = Math.max(0, Math.min(Particles.NAMES.length - 1, s.get("partType").getAsInt()));
                if (s.has("clickDelay")) Settings.clickDelay = Math.max(1, Math.min(10, s.get("clickDelay").getAsInt()));
                if (s.has("preset")) Settings.preset = Math.max(0, Math.min(Settings.PRESETS.length - 1, s.get("preset").getAsInt()));
                if (s.has("autoPreset")) Settings.autoPreset = s.get("autoPreset").getAsBoolean();
            }
            if (root.has("hud")) {
                JsonObject hud = root.getAsJsonObject("hud");
                for (int i = 0; i < HudPos.N; i++)
                    if (hud.has(HudPos.NAMES[i])) {
                        JsonArray a = hud.getAsJsonArray(HudPos.NAMES[i]);
                        HudPos.set(i, a.get(0).getAsInt(), a.get(1).getAsInt());
                    }
                HudPos.save();
            }
            active = name;
            Files.writeString(root().resolve("active.txt"), name);
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean delete(String name) {
        name = clean(name);
        try { return Files.deleteIfExists(dir().resolve(name + ".json")); } catch (Exception e) { return false; }
    }

    /** При старте: подгружаем последний активный профиль (если он есть). */
    public static void loadActive() {
        try {
            Path a = root().resolve("active.txt");
            if (Files.exists(a)) active = clean(Files.readString(a));
            if (active.isEmpty()) active = "default";
            load(active);
        } catch (Exception ignored) { }
    }

    private static void say(String t) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal("[NANO] " + t), false);
    }

    public static void command(String args) {
        args = args.trim();
        String[] a = args.split("\\s+", 2);
        String cmd = a[0].toLowerCase(), name = a.length > 1 ? a[1] : "";
        switch (cmd) {
            case "save" -> say(save(name.isEmpty() ? active : name) ? "Сохранён конфиг: " + active : "Не удалось сохранить");
            case "load" -> say(load(name) ? "Загружен конфиг: " + active : "Нет такого конфига");
            case "delete", "del" -> say(delete(name) ? "Удалён: " + clean(name) : "Нет такого конфига");
            default -> say("Конфиги: " + String.join(", ", list()) + "  (активный: " + active + ")  |  !cfg save|load|delete <имя>");
        }
    }
}

package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * События по серверам (1 FunTime, 2 ReallyWorld, 3 HolyWorld). Список и тексты-триггеры лежат в
 * config/glatvisual-events.json: когда в чате появляется trigger, на HUD запускается таймер.
 */
public final class Events {
    public static final class Def {
        public String name, trigger; public int seconds; public boolean enabled = true;
        Def(String n, String t, int s) { name = n; trigger = t; seconds = s; }
    }
    private static final class Active { String name; long end; }

    private static final String[] KEYS = {"", "funtime", "reallyworld", "holyworld"};
    public static final List<List<Def>> BY_SERVER = new ArrayList<>();
    public static int selected = 1;

    private static final ArrayList<Active> active = new ArrayList<>(8);
    public static final ArrayList<String> lines = new ArrayList<>(8);
    private static int tickCount;

    static { for (int i = 0; i < 4; i++) BY_SERVER.add(new ArrayList<>()); }
    private Events() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-events.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) {
                for (int s = 1; s <= 3; s++) {
                    BY_SERVER.get(s).add(new Def("Событие 1", "ТЕКСТ ИЗ ЧАТА 1", 300));
                    BY_SERVER.get(s).add(new Def("Событие 2", "ТЕКСТ ИЗ ЧАТА 2", 600));
                }
                save();
                return;
            }
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (int s = 1; s <= 3; s++) {
                BY_SERVER.get(s).clear();
                if (!root.has(KEYS[s])) continue;
                for (JsonElement el : root.getAsJsonArray(KEYS[s])) {
                    JsonObject o = el.getAsJsonObject();
                    Def d = new Def(o.get("name").getAsString(), o.get("trigger").getAsString(),
                            o.has("seconds") ? o.get("seconds").getAsInt() : 0);
                    if (o.has("enabled")) d.enabled = o.get("enabled").getAsBoolean();
                    BY_SERVER.get(s).add(d);
                }
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            for (int s = 1; s <= 3; s++) {
                JsonArray arr = new JsonArray();
                for (Def d : BY_SERVER.get(s)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("name", d.name); o.addProperty("trigger", d.trigger);
                    o.addProperty("seconds", d.seconds); o.addProperty("enabled", d.enabled);
                    arr.add(o);
                }
                root.add(KEYS[s], arr);
            }
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
        } catch (Exception ignored) { }
    }

    public static void onMessage(String text) {
        if (!Mod.EVENTS.enabled || text == null || text.isEmpty()) return;
        int s = Settings.preset > 0 ? Settings.preset : selected;
        String low = text.toLowerCase();
        for (Def d : BY_SERVER.get(s)) {
            if (!d.enabled || d.trigger == null || d.trigger.isBlank()) continue;
            if (!low.contains(d.trigger.toLowerCase())) continue;
            long end = System.currentTimeMillis() + (d.seconds > 0 ? d.seconds : 5) * 1000L;
            Active found = null;
            for (Active a : active) if (a.name.equals(d.name)) { found = a; break; }
            if (found == null) { found = new Active(); found.name = d.name; active.add(found); }
            found.end = end;
        }
    }

    public static void tick() {
        if (++tickCount % 5 != 0) return;
        long now = System.currentTimeMillis();
        active.removeIf(a -> a.end <= now);
        lines.clear();
        for (Active a : active) {
            int t = (int) ((a.end - now) / 1000);
            lines.add(a.name + "  " + (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60));
        }
    }
}

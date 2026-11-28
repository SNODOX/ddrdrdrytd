package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Метки. Чат: "!wp add имя" (текущая позиция), "!wp del имя", "!wp list". Точка смерти ставится сама ("Death").
 * Метки хранятся отдельно для каждого сервера и измерения: config/glatvisual-waypoints.json.
 */
public final class Waypoints {
    public static final class Wp { public String server, dim, name; public double x, y, z; }
    private static final ArrayList<Wp> all = new ArrayList<>(), here = new ArrayList<>();
    private static final int[] out = new int[2];
    private Waypoints() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-waypoints.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            for (JsonElement el : JsonParser.parseString(Files.readString(file())).getAsJsonArray()) {
                JsonObject o = el.getAsJsonObject();
                Wp w = new Wp();
                w.server = o.get("server").getAsString(); w.dim = o.get("dim").getAsString(); w.name = o.get("name").getAsString();
                w.x = o.get("x").getAsDouble(); w.y = o.get("y").getAsDouble(); w.z = o.get("z").getAsDouble();
                all.add(w);
            }
        } catch (Exception ignored) { }
    }

    private static void save() {
        try {
            JsonArray a = new JsonArray();
            for (Wp w : all) {
                JsonObject o = new JsonObject();
                o.addProperty("server", w.server); o.addProperty("dim", w.dim); o.addProperty("name", w.name);
                o.addProperty("x", w.x); o.addProperty("y", w.y); o.addProperty("z", w.z);
                a.add(o);
            }
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(a));
        } catch (Exception ignored) { }
    }

    private static String server(Minecraft mc) { var s = mc.getCurrentServer(); return s == null ? "singleplayer" : s.ip.toLowerCase(); }
    private static String dim(Minecraft mc) { return mc.level.dimension().toString(); }

    public static List<Wp> here() { return here; }

    public static void refresh(Minecraft mc) {
        here.clear();
        if (mc.level == null) return;
        String s = server(mc), d = dim(mc);
        for (Wp w : all) if (w.server.equals(s) && w.dim.equals(d)) here.add(w);
    }

    private static void add(Minecraft mc, String name, double x, double y, double z) {
        Wp w = new Wp();
        w.server = server(mc); w.dim = dim(mc); w.name = name; w.x = x; w.y = y; w.z = z;
        all.add(w); save(); refresh(mc);
    }

    public static void setDeath(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        String s = server(mc), d = dim(mc);
        all.removeIf(w -> w.server.equals(s) && w.dim.equals(d) && w.name.equals("Death"));
        add(mc, "Death", x, y, z);
    }

    private static void say(Minecraft mc, String t) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[NANO] " + t), false);
    }

    public static void command(String args) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        args = args.trim();
        if (args.isEmpty() || args.equalsIgnoreCase("list")) {
            if (here.isEmpty()) { say(mc, "Меток нет. !wp add <имя>"); return; }
            for (Wp w : here) say(mc, w.name + "  " + (int) w.x + " " + (int) w.y + " " + (int) w.z);
        } else if (args.regionMatches(true, 0, "add", 0, 3)) {
            String name = args.substring(3).trim();
            if (name.isEmpty()) name = "WP" + (here.size() + 1);
            add(mc, name, mc.player.getX(), mc.player.getY(), mc.player.getZ());
            say(mc, "Метка добавлена: " + name);
        } else if (args.regionMatches(true, 0, "del", 0, 3)) {
            String name = args.substring(3).trim();
            boolean ok = all.removeIf(w -> here.contains(w) && w.name.equalsIgnoreCase(name));
            save(); refresh(mc);
            say(mc, ok ? "Метка удалена: " + name : "Нет такой метки");
        } else say(mc, "!wp add <имя> | !wp del <имя> | !wp list");
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc, int sw, int sh) {
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        for (int i = 0, n = Math.min(here.size(), 24); i < n; i++) {
            Wp w = here.get(i);
            if (!Proj.project(w.x, w.y + 1.0, w.z, out)) continue;
            if (out[0] < 0 || out[1] < 0 || out[0] > sw || out[1] > sh) continue;
            double dx = w.x - px, dy = w.y - py, dz = w.z - pz;
            String label = w.name + "  " + (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + " m";
            Draw.rect(g, out[0] - 3, out[1] - 3, 7, 7, 0xFF000000);
            Draw.rect(g, out[0] - 2, out[1] - 2, 5, 5, Draw.accent(i * 20));
            Draw.text(g, label, out[0] - Draw.width(label) / 2, out[1] - 14, 0xFFFFFFFF);
        }
    }
}

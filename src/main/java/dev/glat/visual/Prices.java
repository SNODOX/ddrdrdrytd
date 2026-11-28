package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.nio.file.*;
import java.util.*;

/**
 * Цены берутся из config/glatvisual-prices.json (ты заполняешь сам): ключ = id предмета
 * ("minecraft:totem_of_undying") или часть названия ("талисман"), значение = цена за 1 шт.
 * Секции: default, funtime, reallyworld, holyworld (по текущему пресету).
 */
public final class Prices {
    private static final String[] KEYS = {"default", "funtime", "reallyworld", "holyworld"};
    private static final List<Map<String, Double>> BY = new ArrayList<>();
    static { for (int i = 0; i < 4; i++) BY.add(new LinkedHashMap<>()); }
    private Prices() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-prices.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) {
                JsonObject root = new JsonObject();
                for (String k : KEYS) root.add(k, new JsonObject());
                Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
                return;
            }
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (int i = 0; i < 4; i++) {
                BY.get(i).clear();
                if (!root.has(KEYS[i])) continue;
                for (var e : root.getAsJsonObject(KEYS[i]).entrySet())
                    BY.get(i).put(e.getKey().toLowerCase(), e.getValue().getAsDouble());
            }
        } catch (Exception ignored) { }
    }

    /** Цена за 1 шт. или -1, если нет в списке. */
    public static double lookup(ItemStack s) {
        Map<String, Double> m = BY.get(Settings.preset);
        if (m.isEmpty()) return -1;
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString().toLowerCase();
        Double p = m.get(id);
        if (p != null) return p;
        String name = s.getHoverName().getString().toLowerCase();
        for (var e : m.entrySet()) if (name.contains(e.getKey())) return e.getValue();
        return -1;
    }
}

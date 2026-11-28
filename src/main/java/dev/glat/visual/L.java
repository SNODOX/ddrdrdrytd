package dev.glat.visual;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

/** Язык интерфейса мода: 0 = English, 1 = Русский, 2 = Українська. Первый запуск показывает окно выбора. */
public final class L {
    public static int lang = 0;
    private static boolean chosen;
    private static final Map<String, String[]> T = new HashMap<>();
    static {
        T.put("Visual", new String[]{"Визуалы", "Візуали"});
        T.put("HUD", new String[]{"HUD", "HUD"});
        T.put("Tools", new String[]{"Инструменты", "Інструменти"});
        T.put("Events", new String[]{"События", "Події"});
        T.put("Particles", new String[]{"Частицы", "Частинки"});
        T.put("AI", new String[]{"ИИ", "ШІ"});
        T.put("Configs", new String[]{"Конфиги", "Конфіги"});
        T.put("Settings", new String[]{"Настройки", "Налаштування"});
        T.put("Edit HUD", new String[]{"Редактор HUD", "Редактор HUD"});
        T.put("Watermark", new String[]{"Ватермарк", "Водяний знак"});
        T.put("Coordinates", new String[]{"Координаты", "Координати"});
        T.put("Potions HUD", new String[]{"Эффекты", "Ефекти"});
        T.put("Armor HUD", new String[]{"Броня", "Броня"});
        T.put("Events HUD", new String[]{"Таймеры событий", "Таймери подій"});
        T.put("Totem Counter", new String[]{"Счётчик тотемов", "Лічильник тотемів"});
        T.put("Cooldowns", new String[]{"Кулдауны", "Кулдауни"});
        T.put("Session Stats", new String[]{"Статистика сессии", "Статистика сесії"});
        T.put("Mini Radar", new String[]{"Мини-радар", "Міні-радар"});
        T.put("TargetHUD", new String[]{"Цель (TargetHUD)", "Ціль (TargetHUD)"});
        T.put("Player Glow", new String[]{"Подсветка игроков", "Підсвітка гравців"});
        T.put("Trajectories", new String[]{"Траектории", "Траєкторії"});
        T.put("Waypoints", new String[]{"Метки", "Мітки"});
        T.put("Zoom", new String[]{"Зум", "Зум"});
        T.put("Damage & Combo", new String[]{"Урон и комбо", "Шкода і комбо"});
        T.put("Price Tooltip", new String[]{"Цены предметов", "Ціни предметів"});
        T.put("Container Buttons", new String[]{"Кнопки сундуков", "Кнопки скринь"});
        T.put("Gemini HUD (!ai)", new String[]{"Gemini на HUD (!ai)", "Gemini на HUD (!ai)"});
        T.put("Radar size", new String[]{"Размер радара", "Розмір радара"});
        T.put("Radar range", new String[]{"Дальность радара", "Дальність радара"});
        T.put("Rainbow theme", new String[]{"Радужная тема", "Райдужна тема"});
        T.put("Radar: show mobs", new String[]{"Радар: мобы", "Радар: моби"});
        T.put("Preset", new String[]{"Пресет", "Пресет"});
        T.put("Auto-detect server", new String[]{"Автоопределение сервера", "Автовизначення сервера"});
        T.put("Performance mode", new String[]{"Режим производительности", "Режим продуктивності"});
        T.put("Click delay", new String[]{"Задержка кликов", "Затримка кліків"});
        T.put("Server", new String[]{"Сервер", "Сервер"});
        T.put("No events for this server", new String[]{"Нет событий для этого сервера", "Немає подій для цього сервера"});
        T.put("Hit particles", new String[]{"Частицы при ударе", "Частинки при ударі"});
        T.put("Trail particles", new String[]{"Шлейф частиц", "Шлейф частинок"});
        T.put("Type", new String[]{"Тип", "Тип"});
        T.put("Active config", new String[]{"Активный конфиг", "Активний конфіг"});
        T.put("Save as new config", new String[]{"Сохранить как новый", "Зберегти як новий"});
        T.put("Overwrite active config", new String[]{"Перезаписать активный", "Перезаписати активний"});
        T.put("click: load", new String[]{"клик: загрузить", "клік: завантажити"});
        T.put("No saved configs yet", new String[]{"Конфигов пока нет", "Конфігів поки немає"});
        T.put("Singleplayer", new String[]{"Одиночная игра", "Одиночна гра"});
        T.put("Multiplayer", new String[]{"Сетевая игра", "Мережева гра"});
        T.put("Options", new String[]{"Настройки", "Налаштування"});
        T.put("Nano Menu", new String[]{"Меню Nano", "Меню Nano"});
        T.put("Language", new String[]{"Язык", "Мова"});
        T.put("Classic menu", new String[]{"Обычное меню", "Звичайне меню"});
        T.put("Quit", new String[]{"Выход", "Вихід"});
        T.put("Space client", new String[]{"Космический клиент", "Космічний клієнт"});
    }
    private L() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual").resolve("lang.txt"); }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            String s = Files.readString(file()).trim();
            lang = s.equals("ru") ? 1 : s.equals("uk") ? 2 : 0;
            chosen = true;
        } catch (Exception ignored) { }
    }

    public static boolean chosen() { return chosen; }

    public static void set(int l) {
        lang = l; chosen = true;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), l == 1 ? "ru" : l == 2 ? "uk" : "en");
        } catch (Exception ignored) { }
    }

    public static String tr(String s) {
        if (lang == 0) return s;
        String[] a = T.get(s);
        return a == null ? s : a[lang - 1];
    }
}

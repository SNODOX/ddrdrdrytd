package dev.glat.visual;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/**
 * Чат с Gemini прямо в меню. Ключ и модель: config/glatvisual-ai.json
 * ({"apiKey":"...","model":"gemini-3.8-flash"}). Запрос уходит асинхронно, игра не подвисает.
 * На сервер Google отправляется только текст, который ты сам ввёл (плюс короткая история чата).
 */
public final class Gemini {
    private static String apiKey = "", model = "gemini-3.8-flash";
    private static HttpClient http;
    public static volatile String reply = "Ask me anything. Put your API key in config/glatvisual-ai.json";
    public static volatile boolean busy;
    public static volatile int version;
    private static final List<String[]> history = Collections.synchronizedList(new ArrayList<>());
    private static final String SYSTEM = "You are a helpful assistant inside a Minecraft mod menu. "
            + "Answer briefly (max 6 short sentences), plain text without markdown, in the language of the question.";

    private Gemini() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("glatvisual-ai.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) {
                JsonObject o = new JsonObject();
                o.addProperty("apiKey", ""); o.addProperty("model", model);
                Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(o));
                return;
            }
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            if (o.has("apiKey")) apiKey = o.get("apiKey").getAsString().trim();
            if (o.has("model") && !o.get("model").getAsString().isBlank()) model = o.get("model").getAsString().trim();
        } catch (Exception ignored) { }
    }

    private static void set(String s) { reply = s; version++; }

    public static void ask(String q) {
        if (busy || q == null || q.isBlank()) return;
        load();   // подхватываем ключ, если ты вписал его, не перезапуская игру
        if (apiKey.isBlank()) { set("API key is empty. Add it to config/glatvisual-ai.json"); return; }
        busy = true;
        set("Thinking...");
        history.add(new String[]{"user", q});
        while (history.size() > 12) history.remove(0);

        JsonObject body = new JsonObject();
        JsonArray contents = new JsonArray();
        synchronized (history) {
            for (String[] h : history) {
                JsonObject c = new JsonObject();
                c.addProperty("role", h[0]);
                JsonArray parts = new JsonArray();
                JsonObject p = new JsonObject(); p.addProperty("text", h[1]); parts.add(p);
                c.add("parts", parts);
                contents.add(c);
            }
        }
        body.add("contents", contents);
        JsonObject sys = new JsonObject(), sp = new JsonObject(); sp.addProperty("text", SYSTEM);
        JsonArray sparts = new JsonArray(); sparts.add(sp); sys.add("parts", sparts);
        body.add("systemInstruction", sys);

        try {
            if (http == null) http = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                            "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .timeout(Duration.ofSeconds(40))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
                String text;
                try {
                    JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                    if (r.statusCode() != 200) {
                        text = o.has("error") ? o.getAsJsonObject("error").get("message").getAsString() : "HTTP " + r.statusCode();
                    } else {
                        StringBuilder sb = new StringBuilder();
                        for (JsonElement pe : o.getAsJsonArray("candidates").get(0).getAsJsonObject()
                                .getAsJsonObject("content").getAsJsonArray("parts")) {
                            JsonObject po = pe.getAsJsonObject();
                            if (po.has("thought") && po.get("thought").getAsBoolean()) continue;
                            if (po.has("text")) sb.append(po.get("text").getAsString());
                        }
                        text = sb.toString().trim();
                        if (text.isEmpty()) text = "(empty answer)";
                        history.add(new String[]{"model", text});
                    }
                } catch (Exception e) { text = "Bad response from API"; }
                set(text);
                busy = false;
            }).exceptionally(ex -> { set("Request failed: " + ex.getMessage()); busy = false; return null; });
        } catch (Exception e) { set("Request failed: " + e.getMessage()); busy = false; }
    }
}

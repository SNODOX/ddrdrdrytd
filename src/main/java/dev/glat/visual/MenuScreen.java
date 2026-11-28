package dev.glat.visual;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final int W = 380, H = 230;
    private static final String[] TABS = {"Visual", "HUD", "Tools", "Events", "Particles", "AI", "Configs", "Settings"};
    private static final String[] SERVERS = {"", "FunTime", "ReallyWorld", "HolyWorld"};
    private int tab = 0, dragging = -1;
    private final List<Mod> visual = new ArrayList<>(), hud = new ArrayList<>(), tools = new ArrayList<>();

    public MenuScreen() {
        super(Component.literal("NANO VISUAL"));
        for (Mod m : Mod.ALL) (m.category.equals("Visual") ? visual : m.category.equals("HUD") ? hud : tools).add(m);
        if (Settings.preset > 0) Events.selected = Settings.preset;
        for (Mod mod : Mod.ALL) {
            String l = Keybinds.label(mod);
            String hint = l.isEmpty() ? "" : "[" + l + "]";
            if (mod == Mod.ZOOM && !Keybinds.zoomLabel().isEmpty())
                hint = (hint.isEmpty() ? "" : hint + "  ") + "hold [" + Keybinds.zoomLabel() + "]";
            if (!hint.isEmpty()) keyHints.put(mod, hint);
        }
    }

    private java.util.List<String> profiles = Configs.list();
    private final java.util.Map<Mod, String> keyHints = new java.util.HashMap<>();

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }
    private int cx() { return x0() + 92; }
    private int cw() { return W - 100; }
    private int rowY(int i) { return y0() + 38 + i * 24; }

    private EditBox input;
    private Button send;
    private int scroll, wrapVersion = -1, wrapW;
    private final List<String> wrapped = new ArrayList<>();

    @Override
    protected void init() {
        input = new EditBox(font, cx(), y0() + 196, cw() - 62, 18, Component.literal("Ask Gemini"));
        input.setMaxLength(300);
        input.setHint(Component.literal("Ask Gemini..."));
        send = Button.builder(Component.literal("Send"), b -> sendQuery()).bounds(cx() + cw() - 58, y0() + 196, 58, 18).build();
        addRenderableWidget(input);
        addRenderableWidget(send);
    }

    private void sendQuery() {
        String q = input.getValue();
        if (q.isBlank()) return;
        Gemini.ask(q);
        input.setValue("");
    }

    private void rewrap() {
        int maxW = cw() - 16;
        wrapped.clear();
        String text = Gemini.reply.replace("**", "").replace("`", "");
        for (String para : text.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String test = line.isEmpty() ? word : line + " " + word;
                if (Draw.width(test) > maxW && !line.isEmpty()) { wrapped.add(line.toString()); line = new StringBuilder(word); }
                else line = new StringBuilder(test);
            }
            wrapped.add(line.toString());
        }
        wrapVersion = Gemini.version; wrapW = maxW; scroll = 0;
    }

    private void aiTab(GuiGraphicsExtractor g) {
        if (wrapVersion != Gemini.version || wrapW != cw() - 16) rewrap();
        int ay = rowY(0);
        Draw.round(g, cx(), ay, cw(), 132, 0xFF151838);
        int maxLines = 12;
        for (int i = 0; i < maxLines && scroll + i < wrapped.size(); i++)
            Draw.text(g, wrapped.get(scroll + i), cx() + 6, ay + 6 + i * 10, 0xFFE6E6F0);
        if (wrapped.size() > maxLines) Draw.text(g, "scroll: mouse wheel", cx() + cw() - 6 - Draw.width("scroll: mouse wheel"), ay + 134, 0xFF666677);
        Draw.text(g, Gemini.busy ? "Gemini is thinking..." : "Gemini", cx(), ay + 134, Draw.accent(40));
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (tab == 5 && input.isFocused() && (e.key() == 257 || e.key() == 335)) { sendQuery(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 5) { scroll = Math.max(0, Math.min(Math.max(0, wrapped.size() - 12), scroll - (int) Math.signum(sy))); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        if (minecraft != null && minecraft.level == null) minecraft.setScreen(new NanoTitleScreen());
        else super.onClose();
    }

    @Override
    public void removed() { Configs.save(Configs.active); super.removed(); }

    // ---------- рендер ----------
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        int x0 = x0(), y0 = y0();
        Draw.beginFrame();
        if (minecraft != null && minecraft.level == null) Space.background(g, width, height);
        else Draw.rect(g, 0, 0, width, height, 0x70000000);
        Draw.round(g, x0, y0, W, H, 0xF00B0D24);
        Draw.rect(g, x0, y0, W, 26, 0xFF111433);
        Draw.rect(g, x0, y0 + 26, W, 1, Draw.accent(0));
        Draw.gradText(g, "NANO VISUAL", x0 + 10, y0 + 9);
        String tag = Settings.PRESETS[Settings.preset] + "  |  RShift";
        Draw.text(g, tag, x0 + W - 10 - Draw.width(tag), y0 + 9, 0xFF777788);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y0 + 36 + i * 20;
            boolean sel = tab == i;
            Draw.round(g, x0 + 8, ty, 76, 18, sel ? 0xFF1F2350 : 0xFF111433);
            if (sel) Draw.rect(g, x0 + 8, ty + 2, 2, 14, Draw.accent(i * 30));
            Draw.text(g, TABS[i], x0 + 16, ty + 5, sel ? 0xFFFFFFFF : 0xFF9999AA);
        }

        Draw.round(g, x0 + 8, y0 + H - 28, 76, 18, 0xFF1F2350);
        Draw.rect(g, x0 + 8, y0 + H - 26, 2, 14, Draw.accent(120));
        Draw.text(g, "Edit HUD", x0 + 16, y0 + H - 23, 0xFFFFFFFF);

        input.visible = tab == 5;
        send.visible = tab == 5;
        switch (tab) {
            case 0 -> modRows(g, visual, mx, my);
            case 1 -> modRows(g, hud, mx, my);
            case 2 -> modRows(g, tools, mx, my);
            case 3 -> eventsTab(g);
            case 4 -> particlesTab(g);
            case 5 -> aiTab(g);
            case 6 -> configsTab(g);
            default -> settingsTab(g);
        }
        super.extractRenderState(g, mx, my, pt);
    }

    private void modRows(GuiGraphicsExtractor g, List<Mod> list, int mx, int my) {
        for (int i = 0; i < list.size(); i++) {
            Mod m = list.get(i);
            int y = rowY(i);
            boolean hov = mx >= cx() && mx <= cx() + cw() && my >= y && my < y + 20;
            Draw.round(g, cx(), y, cw(), 20, hov ? 0xFF1D2148 : 0xFF151838);
            Draw.text(g, m.name, cx() + 8, y + 6, 0xFFFFFFFF);
            String kh = keyHints.get(m);
            if (kh != null) Draw.text(g, kh, cx() + cw() - 40 - Draw.width(kh), y + 6, 0xFF9999AA);
            toggle(g, cx() + cw() - 32, y + 5, m.enabled, i);
        }
    }

    private void eventsTab(GuiGraphicsExtractor g) {
        int sy = rowY(0);
        Draw.round(g, cx(), sy, cw(), 20, 0xFF151838);
        Draw.text(g, "Server", cx() + 8, sy + 6, 0xFFFFFFFF);
        String s = "< " + SERVERS[Events.selected] + " >";
        Draw.text(g, s, cx() + cw() - 8 - Draw.width(s), sy + 6, Draw.accent(30));

        List<Events.Def> defs = Events.BY_SERVER.get(Events.selected);
        for (int i = 0; i < Math.min(defs.size(), 6); i++) {
            Events.Def d = defs.get(i);
            int y = rowY(i + 1);
            Draw.round(g, cx(), y, cw(), 20, 0xFF151838);
            Draw.text(g, d.name, cx() + 8, y + 6, 0xFFFFFFFF);
            String t = d.seconds > 0 ? (d.seconds / 60) + ":" + (d.seconds % 60 < 10 ? "0" : "") + (d.seconds % 60) : "-";
            Draw.text(g, t, cx() + cw() - 70, y + 6, 0xFF777788);
            toggle(g, cx() + cw() - 32, y + 5, d.enabled, i);
        }
        if (defs.isEmpty()) Draw.text(g, "No events for this server", cx() + 8, rowY(1) + 6, 0xFF777788);
        Draw.text(g, "Edit names and chat triggers: config/glatvisual-events.json", cx(), y0() + H - 14, 0xFF666677);
    }

    private void configsTab(GuiGraphicsExtractor g) {
        int y = rowY(0);
        Draw.round(g, cx(), y, cw(), 20, 0xFF151838);
        Draw.text(g, "Active config", cx() + 8, y + 6, 0xFFFFFFFF);
        Draw.text(g, Configs.active, cx() + cw() - 8 - Draw.width(Configs.active), y + 6, Draw.accent(30));
        button(g, 1, "Save as new config");
        button(g, 2, "Overwrite active config");
        for (int i = 0; i < Math.min(profiles.size(), 5); i++) {
            String n = profiles.get(i);
            int ry = rowY(3 + i);
            Draw.round(g, cx(), ry, cw(), 20, 0xFF151838);
            Draw.text(g, n, cx() + 8, ry + 6, n.equals(Configs.active) ? Draw.accent(i * 20) : 0xFFFFFFFF);
            Draw.text(g, "click: load", cx() + cw() - 8 - Draw.width("click: load"), ry + 6, 0xFF777788);
        }
        if (profiles.isEmpty()) Draw.text(g, "No saved configs yet", cx() + 8, rowY(3) + 6, 0xFF777788);
        Draw.text(g, "!cfg save|load|delete <name>   |   config/glatvisual/profiles", cx(), y0() + H - 14, 0xFF666677);
    }

    private void button(GuiGraphicsExtractor g, int i, String label) {
        int y = rowY(i);
        Draw.round(g, cx(), y, cw(), 20, 0xFF1F2350);
        Draw.rect(g, cx(), y + 2, 2, 16, Draw.accent(i * 30));
        Draw.text(g, label, cx() + 8, y + 6, 0xFFFFFFFF);
    }

    private void particlesTab(GuiGraphicsExtractor g) {
        row(g, 0, "Hit particles", Settings.partHit);
        row(g, 1, "Trail particles", Settings.partTrail);
        int y = rowY(2);
        Draw.round(g, cx(), y, cw(), 20, 0xFF151838);
        Draw.text(g, "Type", cx() + 8, y + 6, 0xFFFFFFFF);
        String s = "< " + Particles.NAMES[Settings.partType] + " >";
        Draw.text(g, s, cx() + cw() - 8 - Draw.width(s), y + 6, Draw.accent(30));
        Draw.text(g, "Enable the Particles module in the Visual tab", cx(), y0() + H - 14, 0xFF666677);
    }

    private void settingsTab(GuiGraphicsExtractor g) {
        slider(g, 0, "Radar size", Settings.radarRadius, 25, 80, "%.0f px");
        slider(g, 1, "Radar range", Settings.radarRange, 16, 128, "%.0f blocks");
        row(g, 2, "Rainbow theme", Settings.rainbow);
        row(g, 3, "Radar: show mobs", Settings.radarMobs);
        int py = rowY(4);
        Draw.round(g, cx(), py, cw(), 20, 0xFF151838);
        Draw.text(g, "Preset", cx() + 8, py + 6, 0xFFFFFFFF);
        String pn = "< " + Settings.PRESETS[Settings.preset] + " >";
        Draw.text(g, pn, cx() + cw() - 8 - Draw.width(pn), py + 6, Draw.accent(30));
        row(g, 5, "Auto-detect server", Settings.autoPreset);
        row(g, 6, "Performance mode", Settings.performance);
        slider(g, 7, "Click delay", Settings.clickDelay, 1, 10, "%.0f tick");
    }

    private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, int seed) {
        Draw.round(g, x, y, 24, 10, on ? Draw.accent(seed * 25) : 0xFF2B2F5C);
        Draw.rect(g, on ? x + 14 : x + 2, y + 2, 8, 6, 0xFFFFFFFF);
    }

    private void row(GuiGraphicsExtractor g, int i, String label, boolean v) {
        int y = rowY(i);
        Draw.round(g, cx(), y, cw(), 20, 0xFF151838);
        Draw.text(g, label, cx() + 8, y + 6, 0xFFFFFFFF);
        toggle(g, cx() + cw() - 32, y + 5, v, i);
    }

    private void slider(GuiGraphicsExtractor g, int i, String label, float v, float min, float max, String fmt) {
        int y = rowY(i);
        Draw.round(g, cx(), y, cw(), 20, 0xFF151838);
        Draw.text(g, label, cx() + 8, y + 6, 0xFFFFFFFF);
        int sx = cx() + 120, sw = cw() - 190;
        Draw.rect(g, sx, y + 9, sw, 3, 0xFF2B2F5C);
        int fill = (int) (sw * (v - min) / (max - min));
        Draw.rect(g, sx, y + 9, fill, 3, Draw.accent(i * 40));
        Draw.rect(g, sx + fill - 2, y + 6, 5, 9, 0xFFFFFFFF);
        String val = String.format(fmt, v);
        Draw.text(g, val, cx() + cw() - 8 - Draw.width(val), y + 6, 0xFFBBBBCC);
    }

    private void applySlider(int idx, double mx) {
        int sx = cx() + 120, sw = cw() - 190;
        float t = (float) Math.max(0, Math.min(1, (mx - sx) / sw));
        if (idx == 0) Settings.radarRadius = Math.round(25 + t * 55);
        if (idx == 1) Settings.radarRange = Math.round(16 + t * 112);
        if (idx == 7) Settings.clickDelay = Math.round(1 + t * 9);
    }

    // ---------- ввод ----------
    private boolean inRow(double mx, double my, int i) {
        int y = rowY(i);
        return mx >= cx() && mx <= cx() + cw() && my >= y && my < y + 20;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        for (int i = 0; i < TABS.length; i++) {
            int ty = y0() + 36 + i * 20;
            if (mx >= x0() + 8 && mx <= x0() + 84 && my >= ty && my < ty + 18) { tab = i; return true; }
        }
        if (mx >= x0() + 8 && mx <= x0() + 84 && my >= y0() + H - 28 && my < y0() + H - 10) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new HudEditorScreen());
            return true;
        }
        if (tab <= 2) {
            List<Mod> list = tab == 0 ? visual : tab == 1 ? hud : tools;
            for (int i = 0; i < list.size(); i++)
                if (inRow(mx, my, i)) { Mod m = list.get(i); m.enabled = !m.enabled; return true; }
        } else if (tab == 3) {
            if (inRow(mx, my, 0)) { Events.selected = Events.selected % 3 + 1; return true; }
            List<Events.Def> defs = Events.BY_SERVER.get(Events.selected);
            for (int i = 0; i < Math.min(defs.size(), 6); i++)
                if (inRow(mx, my, i + 1)) { Events.Def d = defs.get(i); d.enabled = !d.enabled; Events.save(); return true; }
        } else if (tab == 4) {
            if (inRow(mx, my, 0)) { Settings.partHit = !Settings.partHit; return true; }
            if (inRow(mx, my, 1)) { Settings.partTrail = !Settings.partTrail; return true; }
            if (inRow(mx, my, 2)) { Settings.partType = (Settings.partType + 1) % Particles.NAMES.length; return true; }
        } else if (tab == 6) {
            if (inRow(mx, my, 1)) { Configs.save(Configs.nextName()); profiles = Configs.list(); return true; }
            if (inRow(mx, my, 2)) { Configs.save(Configs.active); profiles = Configs.list(); return true; }
            for (int i = 0; i < Math.min(profiles.size(), 5); i++)
                if (inRow(mx, my, 3 + i)) { Configs.load(profiles.get(i)); return true; }
        } else if (tab == 5) {
            // виджеты (поле ввода и Send) обрабатывают клики сами
        } else {
            for (int i = 0; i < 8; i++) {
                if (!inRow(mx, my, i)) continue;
                if (i < 2 || i == 7) { dragging = i; applySlider(i, mx); }
                else if (i == 2) Settings.rainbow = !Settings.rainbow;
                else if (i == 3) Settings.radarMobs = !Settings.radarMobs;
                else if (i == 4) { Settings.autoPreset = false; Settings.preset = (Settings.preset + 1) % Settings.PRESETS.length; }
                else if (i == 5) Settings.autoPreset = !Settings.autoPreset;
                else Settings.performance = !Settings.performance;
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging >= 0) { applySlider(dragging, e.x()); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragging = -1; return super.mouseReleased(e); }
}

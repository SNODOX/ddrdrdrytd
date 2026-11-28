package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Тяжёлое (цели радара, строки координат/эффектов/статистики, кулдауны) считается в тике и кэшируется;
 * в кадре только отрисовка. Положение каждого элемента = база + смещение из HudPos (редактор HUD).
 */
public final class Hud {
    public static boolean editing;

    private static final ArrayList<Entity> radarTargets = new ArrayList<>(32);
    private static final ArrayList<String> potionLines = new ArrayList<>(8);
    private static final ArrayList<String> statsLines = new ArrayList<>(4);
    private static long lowMask;
    private static String coords = "";
    private static int coordsW, lastX = Integer.MIN_VALUE, lastY, lastZ, tickCount;
    private static int totemCount;
    private static ItemStack totemStack, pearlStack;

    // кулдауны
    private static final ItemStack[] cdStack = new ItemStack[10];
    private static final float[] cdPct = new float[10];
    private static final String[] cdLabel = new String[10];
    private static final int[] cdStart = new int[10];
    private static int cdN;

    private static float animHealth = -1;
    private static int lastTenths = -1;
    private static String hpStr = "";

    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final List<String> SAMPLE_EVENTS = List.of("Event 1  3:00", "Event 2  9:10");
    private static final List<String> SAMPLE_POTIONS = List.of("Speed 2  4:12", "Strength  1:47");
    private static final List<String> SAMPLE_STATS = List.of("Kills 0   Deaths 0", "K/D 0", "Time 0:00", "Ping 0 ms");
    private static final int[] tmp = new int[2];

    private Hud() {}

    // ---------- тик: кэшируем ----------
    public static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.level == null) { radarTargets.clear(); potionLines.clear(); cdN = 0; return; }
        tickCount++;
        if (tickCount % 20 == 0) Waypoints.refresh(mc);

        if (Mod.RADAR.enabled && tickCount % (Settings.performance ? 2 : 1) == 0) collectRadar(mc, p);

        if (Mod.INFO.enabled) {
            int x = Mth.floor(p.getX()), y = Mth.floor(p.getY()), z = Mth.floor(p.getZ());
            if (x != lastX || y != lastY || z != lastZ) {
                lastX = x; lastY = y; lastZ = z;
                coords = "XYZ  " + x + "  " + y + "  " + z;
                coordsW = Draw.width(coords);
            }
        }
        if (Mod.POTIONS.enabled && tickCount % 10 == 0) updatePotions(p);
        if (Mod.TOTEMS.enabled && tickCount % 10 == 0) {
            int c = 0;
            var inv = p.getInventory();
            for (int i = 0; i < 36; i++) {
                var s = inv.getItem(i);
                if (s.is(Items.TOTEM_OF_UNDYING)) c += s.getCount();
            }
            if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) c += p.getOffhandItem().getCount();
            totemCount = c;
        }
        if (Mod.COOLDOWNS.enabled) updateCooldowns(p);
        if (Mod.STATS.enabled && tickCount % 10 == 0) updateStats(mc, p);
    }

    private static void collectRadar(Minecraft mc, Player me) {
        radarTargets.clear();
        double max = Settings.radarRange * 1.1, max2 = max * max;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == me) continue;
            boolean ok = e instanceof Player || (Settings.radarMobs && e instanceof Monster);
            if (ok && me.distanceToSqr(e) <= max2) radarTargets.add(e);
        }
    }

    private static void updatePotions(Player p) {
        potionLines.clear();
        lowMask = 0;
        int i = 0;
        for (var e : p.getActiveEffects()) {
            if (i >= 8) break;
            int t = e.getDuration() / 20;
            String s = e.getEffect().value().getDisplayName().getString()
                    + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "")
                    + "  " + (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60);
            if (e.getDuration() < 200) lowMask |= 1L << i;
            potionLines.add(s);
            i++;
        }
    }

    /** Кулдауны, которые клиент знает (ванильные предметы и предметы сервера с кулдауном). */
    private static void updateCooldowns(Player p) {
        cdN = 0;
        var cds = p.getCooldowns();
        for (int i = 0; i < 10; i++) {
            ItemStack s = i < 9 ? p.getInventory().getItem(i) : p.getOffhandItem();
            float pct = s.isEmpty() ? 0f : cds.getCooldownPercent(s, 0f);
            if (pct > 0f) {
                if (cdStart[i] == 0) cdStart[i] = tickCount;
                int el = tickCount - cdStart[i];
                // оставшееся время по скорости убывания: rem = pct * elapsed / (1 - pct)
                float rem = (el >= 1 && pct < 1f) ? pct * el / (1f - pct) / 20f : -1f;
                int tenths = Math.round(rem * 10);
                cdStack[cdN] = s; cdPct[cdN] = pct;
                cdLabel[cdN] = rem < 0 ? "..." : (tenths / 10) + "." + (tenths % 10);
                cdN++;
            } else cdStart[i] = 0;
        }
    }

    private static void updateStats(Minecraft mc, Player p) {
        statsLines.clear();
        long secs = Math.max(0, (System.currentTimeMillis() - Combat.sessionStart) / 1000);
        long h = secs / 3600, m = (secs / 60) % 60, s = secs % 60;
        String time = (h > 0 ? h + ":" + (m < 10 ? "0" : "") : "") + m + ":" + (s < 10 ? "0" : "") + s;
        String kd = Combat.deaths == 0 ? String.valueOf(Combat.kills) : String.valueOf(Math.round(Combat.kills * 100.0 / Combat.deaths) / 100.0);
        var cn = mc.getConnection();
        var info = cn == null ? null : cn.getPlayerInfo(p.getUUID());
        statsLines.add("Kills " + Combat.kills + "   Deaths " + Combat.deaths);
        statsLines.add("K/D " + kd);
        statsLines.add("Time " + time);
        if (info != null) statsLines.add("Ping " + info.getLatency() + " ms");
    }

    // ---------- кадр: только рисуем ----------
    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        if (Settings.autoPreset && tickCount % 40 == 0) Settings.detect(mc);
        Draw.beginFrame();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Proj.begin(mc, mc.player, sw, sh);

        if (Mod.WATERMARK.enabled) watermark(g, mc);
        if (Mod.RADAR.enabled) radar(g, mc);
        if (Mod.EVENTS.enabled) events(g);
        if (Mod.INFO.enabled) coords(g, sw);
        if (Mod.POTIONS.enabled) potions(g, sw);
        if (Mod.ARMOR.enabled) armor(g, mc, sw, sh);
        if (Mod.TOTEMS.enabled) totems(g, sw, sh);
        if (Mod.COOLDOWNS.enabled) cooldowns(g, sw, sh);
        if (Mod.STATS.enabled) stats(g, sw);
        if (Mod.AI.enabled) Ai.render(g, sh);
        if (Mod.DAMAGE.enabled) Combat.render(g, sw, sh);
        if (Mod.WAYPOINTS.enabled) Waypoints.render(g, mc, sw, sh);
        if (Mod.TRAJ.enabled) Trajectory.render(g, mc, sw, sh);
        if (Mod.TARGETHUD.enabled) targetHud(g, mc, sw, sh);
    }

    private static void watermark(GuiGraphicsExtractor g, Minecraft mc) {
        String tail = "  |  " + mc.player.getName().getString() + "  |  " + mc.getFps() + " fps";
        int w = Draw.width("NANO VISUAL") + Draw.width(tail) + 12;
        int x = 4 + HudPos.dx[HudPos.WATERMARK], y = 4 + HudPos.dy[HudPos.WATERMARK];
        Draw.round(g, x, y, w, 16, 0xB00A0C1F);
        Draw.rect(g, x + 1, y, w - 2, 1, Draw.accent(0));
        if (Settings.performance) Draw.text(g, "NANO VISUAL", x + 6, y + 4, Draw.accent(0));
        else Draw.gradText(g, "NANO VISUAL", x + 6, y + 4);
        Draw.text(g, tail, x + 6 + Draw.width("NANO VISUAL"), y + 4, 0xFFBBBBCC);
        HudPos.rec(HudPos.WATERMARK, x, y, w, 16);
    }

    private static void events(GuiGraphicsExtractor g) {
        List<String> L = (editing && Events.lines.isEmpty()) ? SAMPLE_EVENTS : Events.lines;
        if (L.isEmpty()) return;
        int w = Draw.width("EVENTS");
        for (int i = 0; i < L.size(); i++) w = Math.max(w, Draw.width(L.get(i)));
        int h = 14 + L.size() * 11;
        int baseY = Mod.RADAR.enabled ? 26 + 2 * Settings.radarRadius + 8 : 26;
        int x = 6 + HudPos.dx[HudPos.EVENTS], y = baseY + HudPos.dy[HudPos.EVENTS];
        Draw.round(g, x, y, w + 12, h, 0xB00A0C1F);
        Draw.rect(g, x + 1, y, w + 10, 1, Draw.accent(0));
        Draw.text(g, "EVENTS", x + 6, y + 3, Draw.accent(10));
        for (int i = 0; i < L.size(); i++) Draw.text(g, L.get(i), x + 6, y + 14 + i * 11, 0xFFE6E6F0);
        HudPos.rec(HudPos.EVENTS, x, y, w + 12, h);
    }

    private static void coords(GuiGraphicsExtractor g, int sw) {
        String s = coords.isEmpty() ? (editing ? "XYZ  0  64  0" : "") : coords;
        if (s.isEmpty()) return;
        int cw = coords.isEmpty() ? Draw.width(s) : coordsW;
        int w = cw + 10;
        int x = sw - w - 4 + HudPos.dx[HudPos.COORDS], y = 4 + HudPos.dy[HudPos.COORDS];
        Draw.round(g, x, y, w, 12, 0xB00A0C1F);
        Draw.rect(g, x + w - 2, y + 1, 2, 10, Draw.accent(0));
        Draw.text(g, s, x + 4, y + 2, 0xFFE6E6F0);
        HudPos.rec(HudPos.COORDS, x, y, w, 12);
    }

    private static void potions(GuiGraphicsExtractor g, int sw) {
        List<String> L = (editing && potionLines.isEmpty()) ? SAMPLE_POTIONS : potionLines;
        if (L.isEmpty()) return;
        int y = 4 + (Mod.INFO.enabled ? 14 : 0) + HudPos.dy[HudPos.POTIONS];
        int y0 = y, maxW = 0;
        for (int i = 0; i < L.size(); i++) {
            String s = L.get(i);
            int w = Draw.width(s) + 10, x = sw - w - 4 + HudPos.dx[HudPos.POTIONS];
            maxW = Math.max(maxW, w);
            Draw.round(g, x, y, w, 12, 0xB00A0C1F);
            Draw.rect(g, x + w - 2, y + 1, 2, 10, Draw.accent(20 + i * 14));
            Draw.text(g, s, x + 4, y + 2, (lowMask & (1L << i)) != 0 ? 0xFFFF6060 : 0xFFE6E6F0);
            y += 13;
        }
        HudPos.rec(HudPos.POTIONS, sw - maxW - 4 + HudPos.dx[HudPos.POTIONS], y0, maxW, y - y0);
    }

    private static void stats(GuiGraphicsExtractor g, int sw) {
        List<String> L = (editing && statsLines.isEmpty()) ? SAMPLE_STATS : statsLines;
        if (L.isEmpty()) return;
        int w = 0;
        for (int i = 0; i < L.size(); i++) w = Math.max(w, Draw.width(L.get(i)));
        w += 12;
        int h = L.size() * 11 + 6;
        int x = sw / 2 - w / 2 + HudPos.dx[HudPos.STATS], y = 24 + HudPos.dy[HudPos.STATS];
        Draw.round(g, x, y, w, h, 0xB00A0C1F);
        Draw.rect(g, x, y + 1, 2, h - 2, Draw.accent(40));
        for (int i = 0; i < L.size(); i++) Draw.text(g, L.get(i), x + 6, y + 3 + i * 11, 0xFFE6E6F0);
        HudPos.rec(HudPos.STATS, x, y, w, h);
    }

    private static void radar(GuiGraphicsExtractor g, Minecraft mc) {
        int r = Settings.radarRadius;
        int x = 6 + HudPos.dx[HudPos.RADAR], y = 26 + HudPos.dy[HudPos.RADAR];
        int cx = x + r, cy = y + r;
        Draw.circleFill(g, cx, cy, r, 0x990A0C26);
        Draw.circleRing(g, cx, cy, r, Draw.accent(0), 0);
        if (!Settings.performance) {
            Draw.circleRing(g, cx, cy, r / 2, 0x40FFFFFF, 1);
            Draw.rect(g, cx - r, cy, r * 2, 1, 0x30FFFFFF);
            Draw.rect(g, cx, cy - r, 1, r * 2, 0x30FFFFFF);
        }

        Player me = mc.player;
        double yaw = Math.toRadians(me.getYRot());
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        float scale = r / Settings.radarRange;
        double max = r - 3;

        for (int i = 0, n = radarTargets.size(); i < n; i++) {
            Entity e = radarTargets.get(i);
            if (e.isRemoved()) continue;
            dot(g, cx, cy, e.getX() - me.getX(), e.getZ() - me.getZ(), cos, sin, scale, max,
                    e instanceof Player ? 0xFFFF4F6F : 0xFFFFA030);
        }
        if (Mod.WAYPOINTS.enabled) {
            var wps = Waypoints.here();
            for (int i = 0; i < wps.size(); i++) {
                var w = wps.get(i);
                dot(g, cx, cy, w.x - me.getX(), w.z - me.getZ(), cos, sin, scale, max, 0xFFFFE040);
            }
        }
        Draw.rect(g, cx - 1, cy - 3, 3, 7, 0xFFFFFFFF);
        Draw.rect(g, cx - 2, cy - 2, 5, 2, 0xFFFFFFFF);
        Draw.rect(g, cx, cy - 4, 1, 1, 0xFFFFFFFF);
        HudPos.rec(HudPos.RADAR, x, y, 2 * r + 1, 2 * r + 1);
    }

    private static void dot(GuiGraphicsExtractor g, int cx, int cy, double dx, double dz, double cos, double sin,
                            float scale, double max, int col) {
        double px = (-dx * cos - dz * sin) * scale;
        double py = -(-dx * sin + dz * cos) * scale;
        double len = Math.sqrt(px * px + py * py);
        if (len > max) { px = px / len * max; py = py / len * max; }
        int ix = cx + (int) Math.round(px), iy = cy + (int) Math.round(py);
        Draw.rect(g, ix - 2, iy - 2, 5, 5, 0xFF000000);
        Draw.rect(g, ix - 1, iy - 1, 3, 3, col);
    }

    private static void armor(GuiGraphicsExtractor g, Minecraft mc, int sw, int sh) {
        int x = sw - 64 + HudPos.dx[HudPos.ARMOR], y = sh - 4 - 4 * 18 + HudPos.dy[HudPos.ARMOR];
        Draw.round(g, x - 3, y - 3, 62, 4 * 18 + 4, 0xA00A0C1F);
        for (int i = 0; i < 4; i++) {
            var st = mc.player.getItemBySlot(ARMOR_SLOTS[i]);
            if (st.isEmpty()) continue;
            int yy = y + i * 18;
            Draw.item(g, st, x, yy);
            int max = st.getMaxDamage();
            if (max > 0) {
                int pct = 100 - st.getDamageValue() * 100 / max;
                Draw.text(g, pct + "%", x + 20, yy + 4, Draw.lerp(0xFFFF4040, 0xFF60FF80, pct / 100f));
            }
        }
        HudPos.rec(HudPos.ARMOR, x - 3, y - 3, 62, 4 * 18 + 4);
    }

    private static void totems(GuiGraphicsExtractor g, int sw, int sh) {
        if (totemStack == null) totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);
        int x = sw / 2 - 44 + HudPos.dx[HudPos.TOTEMS], y = sh / 2 + 8 + HudPos.dy[HudPos.TOTEMS];
        Draw.round(g, x - 2, y - 2, 40, 20, 0xA00A0C1F);
        Draw.item(g, totemStack, x, y);
        int col = totemCount == 0 ? 0xFFFF5050 : totemCount == 1 ? 0xFFFFB040 : 0xFFFFFFFF;
        Draw.text(g, "x" + totemCount, x + 19, y + 4, col);
        HudPos.rec(HudPos.TOTEMS, x - 2, y - 2, 40, 20);
    }

    private static void cooldowns(GuiGraphicsExtractor g, int sw, int sh) {
        int n = cdN;
        boolean sample = editing && n == 0;
        if (sample) {
            if (pearlStack == null) pearlStack = new ItemStack(Items.ENDER_PEARL);
            n = 2;
        }
        if (n == 0) return;
        int x0 = sw / 2 - 91 + HudPos.dx[HudPos.COOLDOWNS], y0 = sh - 80 + HudPos.dy[HudPos.COOLDOWNS];
        for (int i = 0; i < n; i++) {
            int cx = x0 + i * 24;
            ItemStack s = sample ? pearlStack : cdStack[i];
            float pct = sample ? 0.6f : cdPct[i];
            String label = sample ? "4.2" : cdLabel[i];
            Draw.round(g, cx - 1, y0 - 1, 22, 32, 0xA00A0C1F);
            Draw.item(g, s, cx + 1, y0 + 1);
            Draw.rect(g, cx + 1, y0 + 1, 16, (int) (16 * pct), 0x90000000);
            Draw.text(g, label, cx + 1, y0 + 20, 0xFFFFFFFF);
        }
        HudPos.rec(HudPos.COOLDOWNS, x0 - 1, y0 - 1, n * 24, 32);
    }

    private static void targetHud(GuiGraphicsExtractor g, Minecraft mc, int sw, int sh) {
        LivingEntity t = editing ? mc.player : (mc.crosshairPickEntity instanceof LivingEntity le ? le : null);
        if (t == null) { animHealth = -1; return; }
        float hp = Math.max(0, t.getHealth()), max = Math.max(1, t.getMaxHealth());
        animHealth = animHealth < 0 ? hp : Mth.lerp(0.12f, animHealth, hp);
        int tenths = Math.round(hp * 10);
        if (tenths != lastTenths) { lastTenths = tenths; hpStr = (tenths / 10) + "." + (tenths % 10) + " HP"; }
        double dd = Math.sqrt(mc.player.distanceToSqr(t));
        int dt = (int) (dd * 10);

        int w = 150, h = 48;
        int x = sw / 2 + 24 + HudPos.dx[HudPos.TARGET], y = sh / 2 + 24 + HudPos.dy[HudPos.TARGET];
        Draw.round(g, x, y, w, h, 0xC00A0C1F);
        Draw.rect(g, x + 1, y, w - 2, 1, Draw.accent(0));
        Draw.text(g, t.getName().getString(), x + 6, y + 5, 0xFFFFFFFF);
        Draw.text(g, hpStr, x + w - 6 - Draw.width(hpStr), y + 5, 0xFFBBBBCC);
        int bx = x + 6, by = y + 17, bw = w - 12;
        Draw.rect(g, bx, by, bw, 6, 0xFF1B1E44);
        Draw.rect(g, bx, by, (int) (bw * Mth.clamp(animHealth / max, 0, 1)), 6, Draw.accent(20));
        for (int i = 0; i < 4; i++) {
            var st = t.getItemBySlot(ARMOR_SLOTS[i]);
            if (!st.isEmpty()) Draw.item(g, st, x + 4 + i * 17, y + 27);
        }
        String ds = (dt / 10) + "." + (dt % 10) + " m";
        Draw.text(g, ds, x + w - 6 - Draw.width(ds), y + 32, 0xFFBBBBCC);
        HudPos.rec(HudPos.TARGET, x, y, w, h);
    }
}

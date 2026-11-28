package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Урон над целью, комбо, убийства/смерти. Только отслеживает, что ты уже сделал; ничего не делает за тебя. */
public final class Combat {
    private static final class Tracked { float health; int until; }
    private static final Map<Integer, Tracked> tracked = new HashMap<>();
    private static final int MAXP = 16;
    private static final double[] px = new double[MAXP], py = new double[MAXP], pz = new double[MAXP];
    private static final String[] label = new String[MAXP];
    private static final long[] born = new long[MAXP];
    private static int pHead;

    public static int combo, kills, deaths;
    public static long sessionStart;
    private static long lastHitMs;
    private static int tickN, lastComboShown = -1;
    private static String comboStr = "";
    private static boolean wasDead;
    private static double lastX, lastY, lastZ;
    private static final int[] out = new int[2];
    private Combat() {}

    public static void onAttack(Player pl, Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (pl != mc.player || !(e instanceof LivingEntity le)) return;
        long now = System.currentTimeMillis();
        combo = (now - lastHitMs < 3000) ? combo + 1 : 1;
        lastHitMs = now;
        Tracked t = tracked.computeIfAbsent(e.getId(), k -> new Tracked());
        t.health = le.getHealth() + le.getAbsorptionAmount();
        t.until = tickN + 60;
    }

    private static void popup(Entity e, float dmg) {
        int t = Math.round(dmg * 10);
        int i = pHead++ % MAXP;
        px[i] = e.getX(); py[i] = e.getY() + e.getBbHeight() + 0.1; pz[i] = e.getZ();
        label[i] = "-" + (t / 10) + "." + (t % 10);
        born[i] = System.currentTimeMillis();
    }

    public static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.level == null) return;
        tickN++;
        long now = System.currentTimeMillis();
        if (sessionStart == 0) sessionStart = now;

        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead) { deaths++; combo = 0; Waypoints.setDeath(lastX, lastY, lastZ); }
        else if (!dead) { lastX = p.getX(); lastY = p.getY(); lastZ = p.getZ(); }
        wasDead = dead;
        if (p.hurtTime > 0 || now - lastHitMs > 3000) combo = 0;

        for (Iterator<Map.Entry<Integer, Tracked>> it = tracked.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Tracked t = en.getValue();
            Entity e = mc.level.getEntity(en.getKey());
            if (!(e instanceof LivingEntity le) || tickN > t.until) { it.remove(); continue; }
            float h = le.getHealth() + le.getAbsorptionAmount();
            if (h < t.health - 0.05f) popup(le, t.health - h);
            t.health = h;
            if (le.isDeadOrDying()) { kills++; it.remove(); }
        }
    }

    public static void render(GuiGraphicsExtractor g, int sw, int sh) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < MAXP; i++) {
            if (label[i] == null) continue;
            float age = (now - born[i]) / 1000f;
            if (age > 1.2f) continue;
            if (!Proj.project(px[i], py[i] + age * 0.8, pz[i], out)) continue;
            int a = Math.max(8, (int) (255 * (1f - age / 1.2f)));
            Draw.text(g, label[i], out[0] - Draw.width(label[i]) / 2, out[1], (a << 24) | 0xFF5050);
        }
        boolean ed = Hud.editing;
        if (combo < 2 && !ed) return;
        int c = ed ? Math.max(combo, 5) : combo;
        if (c != lastComboShown) { lastComboShown = c; comboStr = "Combo x" + c; }
        int w = Draw.width(comboStr) + 12;
        int x = sw / 2 - w / 2 + HudPos.dx[HudPos.COMBO], y = sh / 2 - 36 + HudPos.dy[HudPos.COMBO];
        Draw.round(g, x, y, w, 14, 0xB00A0C1F);
        Draw.rect(g, x + 1, y, w - 2, 1, Draw.accent(0));
        Draw.text(g, comboStr, x + 6, y + 3, Draw.accent(30));
        HudPos.rec(HudPos.COMBO, x, y, w, 14);
    }
}

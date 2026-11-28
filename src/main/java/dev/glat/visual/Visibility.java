package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.BitSet;

/** Какие игроки видны напрямую (line of sight). Считается раз в 2-3 тика, а не каждый кадр. */
public final class Visibility {
    private static final BitSet visible = new BitSet();
    private static int t;
    private Visibility() {}

    public static boolean isVisible(Entity e) {
        int id = e.getId();
        return id >= 0 && visible.get(id);
    }

    public static void tick(Minecraft mc) {
        if (!Mod.GLOW.enabled || mc.player == null || mc.level == null) { visible.clear(); return; }
        if ((++t % (Settings.performance ? 3 : 2)) != 0) return;
        visible.clear();
        Player me = mc.player;
        double max = Settings.glowRange * Settings.glowRange;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == me || !(e instanceof Player p) || p.isSpectator()) continue;
            if (me.distanceToSqr(p) <= max && me.hasLineOfSight(p)) visible.set(p.getId());
        }
    }
}

package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Косметические частицы (только у тебя на клиенте): эффект при ударе и след за ногами. */
public final class Particles {
    public static final String[] NAMES = {"Hearts", "Crit", "End rod", "Flame", "Soul flame", "Enchant hit"};
    private static final ParticleOptions[] TYPES = {ParticleTypes.HEART, ParticleTypes.CRIT, ParticleTypes.END_ROD,
            ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.ENCHANTED_HIT};
    private static int tick;
    private Particles() {}

    public static void onHit(Player attacker, Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (!Mod.PARTICLES.enabled || !Settings.partHit || attacker != mc.player || mc.level == null) return;
        AABB b = target.getBoundingBox();
        int n = Settings.performance ? 6 : 14;
        ParticleOptions t = TYPES[Settings.partType];
        var r = mc.level.getRandom();
        for (int i = 0; i < n; i++) {
            double x = b.minX + r.nextDouble() * (b.maxX - b.minX);
            double y = b.minY + r.nextDouble() * (b.maxY - b.minY);
            double z = b.minZ + r.nextDouble() * (b.maxZ - b.minZ);
            mc.level.addParticle(t, x, y, z, (r.nextDouble() - 0.5) * 0.2, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.2);
        }
    }

    public static void tick(Minecraft mc) {
        if (!Mod.PARTICLES.enabled || !Settings.partTrail || mc.player == null || mc.level == null) return;
        if (++tick % (Settings.performance ? 3 : 1) != 0) return;
        Vec3 dm = mc.player.getDeltaMovement();
        if (dm.x * dm.x + dm.z * dm.z < 0.0025) return;
        mc.level.addParticle(TYPES[Settings.partType], mc.player.getX(), mc.player.getY() + 0.1, mc.player.getZ(), 0, 0.02, 0);
    }
}

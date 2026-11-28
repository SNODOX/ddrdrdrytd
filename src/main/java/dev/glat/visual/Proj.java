package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Проекция мировых точек на экран (вертикальный FOV, с учётом зума). */
public final class Proj {
    private static double ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, scale;
    private static int sw, sh;
    private Proj() {}

    public static void begin(Minecraft mc, Player p, int w, int h) {
        sw = w; sh = h;
        double yaw = Math.toRadians(p.getYRot()), pit = Math.toRadians(p.getXRot());
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pit), sp = Math.sin(pit);
        fx = -sy * cp; fy = -sp; fz = cy * cp;
        rx = -cy; rz = -sy;
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        scale = (sh / 2.0) / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0) * Zoom.factor();
        ex = p.getX(); ey = p.getEyeY(); ez = p.getZ();
    }

    /** true, если точка перед камерой; out = {x, y} в GUI-координатах. */
    public static boolean project(double x, double y, double z, int[] out) {
        double dx = x - ex, dy = y - ey, dz = z - ez;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.1) return false;
        out[0] = (int) (sw / 2.0 + (dx * rx + dz * rz) / depth * scale);
        out[1] = (int) (sh / 2.0 - (dx * ux + dy * uy + dz * uz) / depth * scale);
        return true;
    }
}

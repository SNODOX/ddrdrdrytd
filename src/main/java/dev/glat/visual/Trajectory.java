package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Предсказание полёта: эндер-жемчуг, снежок, трезубец, стрела из лука. Рисуется поверх экрана. */
public final class Trajectory {
    private static final int MAX = 100;
    private static final double[] xs = new double[MAX + 1], ys = new double[MAX + 1], zs = new double[MAX + 1];
    private static int n;
    private static boolean hitEntity, landed;
    private static String hitName = "";

    // кэш: пересчёт только если изменилось прицеливание / позиция / предмет
    private static double kYaw, kPitch, kX, kY, kZ; private static int kType, kTicks;
    private static float speed, gravity;

    private Trajectory() {}

    private static int detect(Player p) {
        speed = 1.5f; gravity = 0.03f;
        if (p.isUsingItem()) {
            ItemStack u = p.getUseItem();
            int t = p.getTicksUsingItem();
            if (u.is(Items.BOW)) {
                float f = t / 20f;
                f = (f * f + f * 2f) / 3f;
                if (f < 0.1f) return 0;
                if (f > 1f) f = 1f;
                speed = f * 3f; gravity = 0.05f;
                return 4;
            }
            if (u.is(Items.TRIDENT) && t >= 10) { speed = 2.5f; gravity = 0.05f; return 3; }
            return 0;
        }
        ItemStack a = p.getMainHandItem(), b = p.getOffhandItem();
        if (a.is(Items.ENDER_PEARL) || b.is(Items.ENDER_PEARL)) return 1;
        if (a.is(Items.SNOWBALL) || b.is(Items.SNOWBALL)) return 2;
        return 0;
    }

    public static void render(GuiGraphicsExtractor g, Minecraft mc, int sw, int sh) {
        Player p = mc.player;
        int type = detect(p);
        if (type == 0) { n = 0; return; }

        double yaw = Math.toRadians(p.getYRot()), pit = Math.toRadians(p.getXRot());
        int ticks = p.getTicksUsingItem();
        if (type != kType || ticks != kTicks || yaw != kYaw || pit != kPitch
                || p.getX() != kX || p.getY() != kY || p.getZ() != kZ) {
            kType = type; kTicks = ticks; kYaw = yaw; kPitch = pit; kX = p.getX(); kY = p.getY(); kZ = p.getZ();
            simulate(mc, p, yaw, pit);
        }
        if (n == 0) return;

        // проекция точек на экран (вертикальный FOV, как в майнкрафте)
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pit), sp = Math.sin(pit);
        double fx = -sy * cp, fy = -sp, fz = cy * cp;
        double rx = -cy, rz = -sy;
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        double fov = Math.toRadians(mc.options.fov().get());
        double scale = (sh / 2.0) / Math.tan(fov / 2.0);
        double ex = p.getX(), ey = p.getEyeY(), ez = p.getZ();

        for (int i = 0; i < n; i++) {
            double dx = xs[i] - ex, dy = ys[i] - ey, dz = zs[i] - ez;
            double depth = dx * fx + dy * fy + dz * fz;
            if (depth < 0.1) continue;
            int px = (int) (sw / 2.0 + (dx * rx + dz * rz) / depth * scale);
            int py = (int) (sh / 2.0 - (dx * ux + dy * uy + dz * uz) / depth * scale);
            if (px < -10 || py < -10 || px > sw + 10 || py > sh + 10) continue;

            boolean last = i == n - 1 && landed;
            if (last) {
                int col = hitEntity ? 0xFFFF4040 : Draw.accent(0);
                Draw.rect(g, px - 3, py - 3, 7, 7, 0xFF000000);
                Draw.rect(g, px - 2, py - 2, 5, 5, col);
                double dd = Math.sqrt(dx * dx + dy * dy + dz * dz);
                String s = (hitEntity ? hitName + "  " : "") + ((int) (dd * 10) / 10.0) + " m";
                Draw.text(g, s, px + 7, py - 4, 0xFFFFFFFF);
            } else if ((i & 1) == 0) {
                Draw.rect(g, px, py, 2, 2, Draw.accent(i * 5));
            }
        }
    }

    private static void simulate(Minecraft mc, Player p, double yaw, double pit) {
        double px = p.getX(), py = p.getEyeY() - 0.1, pz = p.getZ();
        double cp = Math.cos(pit);
        double vx = -Math.sin(yaw) * cp * speed, vy = -Math.sin(pit) * speed, vz = Math.cos(yaw) * cp * speed;
        Vec3 dm = p.getDeltaMovement();
        vx += dm.x; vz += dm.z;
        if (!p.onGround()) vy += dm.y;

        n = 0; landed = false; hitEntity = false;
        Vec3 pos = new Vec3(px, py, pz);
        for (int step = 0; step < MAX; step++) {
            Vec3 next = new Vec3(px + vx, py + vy, pz + vz);
            Vec3 end = next;
            boolean stop = false;

            BlockHitResult bh = mc.level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (bh.getType() != HitResult.Type.MISS) { end = bh.getLocation(); stop = true; }

            AABB seg = new AABB(pos, end).inflate(1.0);
            for (Entity e : mc.level.getEntities(p, seg, x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator())) {
                Optional<Vec3> c = e.getBoundingBox().inflate(0.3).clip(pos, end);
                if (c.isPresent()) { end = c.get(); stop = true; hitEntity = true; hitName = e.getName().getString(); break; }
            }

            xs[n] = end.x; ys[n] = end.y; zs[n] = end.z; n++;
            if (stop) { landed = true; break; }
            pos = next; px = next.x; py = next.y; pz = next.z;
            vx *= 0.99; vy *= 0.99; vz *= 0.99; vy -= gravity;
            if (py < -80) break;
        }
    }
}

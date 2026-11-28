package dev.glat.visual;

public final class Zoom {
    public static float target = 1f, cur = 1f;
    private Zoom() {}
    /** Вызывается каждый кадр из миксина: плавно подтягивает текущий зум к целевому. */
    public static float factor() {
        cur += (target - cur) * 0.25f;
        if (Math.abs(target - cur) < 0.002f) cur = target;
        return cur;
    }
}

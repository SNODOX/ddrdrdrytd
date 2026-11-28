package dev.glat.visual;

import java.util.List;

public final class Mod {
    public final String name, category;
    public boolean enabled = true;
    public Mod(String name, String category) { this.name = name; this.category = category; }

    // HUD
    public static final Mod WATERMARK = new Mod("Watermark", "HUD");
    public static final Mod INFO      = new Mod("Coordinates", "HUD");
    public static final Mod POTIONS   = new Mod("Potions HUD", "HUD");
    public static final Mod ARMOR     = new Mod("Armor HUD", "HUD");
    public static final Mod EVENTS    = new Mod("Events HUD", "HUD");
    public static final Mod TOTEMS    = new Mod("Totem Counter", "HUD");
    public static final Mod COOLDOWNS = new Mod("Cooldowns", "HUD");
    public static final Mod STATS     = new Mod("Session Stats", "HUD");
    // Visual
    public static final Mod RADAR     = new Mod("Mini Radar", "Visual");
    public static final Mod TARGETHUD = new Mod("TargetHUD", "Visual");
    public static final Mod GLOW      = new Mod("Player Glow", "Visual");
    public static final Mod TRAJ      = new Mod("Trajectories", "Visual");
    public static final Mod PARTICLES = new Mod("Particles", "Visual");
    public static final Mod WAYPOINTS = new Mod("Waypoints", "Visual");
    public static final Mod ZOOM      = new Mod("Zoom", "Visual");
    public static final Mod DAMAGE    = new Mod("Damage & Combo", "Visual");
    // Tools
    public static final Mod PRICES    = new Mod("Price Tooltip", "Tools");
    public static final Mod BUTTONS   = new Mod("Container Buttons", "Tools");
    public static final Mod AI        = new Mod("Gemini HUD (!ai)", "Tools");

    public static final List<Mod> ALL = List.of(WATERMARK, INFO, POTIONS, ARMOR, EVENTS, TOTEMS, COOLDOWNS, STATS,
            RADAR, TARGETHUD, GLOW, TRAJ, PARTICLES, WAYPOINTS, ZOOM, DAMAGE, PRICES, BUTTONS, AI);

    public String id() { return name.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", ""); }
}

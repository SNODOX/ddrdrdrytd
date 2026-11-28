package dev.glat.visual;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class GlatVisual implements ClientModInitializer {
    public static KeyMapping OPEN_MENU;

    @Override
    public void onInitializeClient() {
        L.load();
        Events.load();
        HudPos.load();
        Waypoints.load();
        Keybinds.register();
        Configs.loadActive();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Configs.save(Configs.active));
        Prices.load();
        ClientSendMessageEvents.ALLOW_CHAT.register(msg -> {
            if (Mod.AI.enabled && msg.regionMatches(true, 0, "!ai ", 0, 4)) { Ai.ask(msg.substring(4)); return false; }
            if (msg.regionMatches(true, 0, "!wp", 0, 3) && (msg.length() == 3 || msg.charAt(3) == ' ')) { Waypoints.command(msg.substring(3)); return false; }
            if (msg.regionMatches(true, 0, "!cfg", 0, 4) && (msg.length() == 4 || msg.charAt(4) == ' ')) { Configs.command(msg.substring(4)); return false; }
            return true;
        });
        Gemini.load();
        ItemTooltipCallback.EVENT.register((stack, ctx, flag, lines) -> {
            if (!Mod.PRICES.enabled || stack.isEmpty()) return;
            double p = Prices.lookup(stack);
            if (p < 0) return;
            String t = "Price: " + String.format("%,.0f", p);
            if (stack.getCount() > 1) t += "   (x" + stack.getCount() + ": " + String.format("%,.0f", p * stack.getCount()) + ")";
            lines.add(Component.literal(t).withStyle(ChatFormatting.GOLD));
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> { Particles.onHit(player, entity); Combat.onAttack(player, entity); return InteractionResult.PASS; });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) Events.onMessage(msg.getString()); });
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, ts) -> Events.onMessage(msg.getString()));
        // Если на 26.3 сигнатура KeyMapping/Category другая — поправь эту строку по подсказке компилятора.
        OPEN_MENU = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.glatvisual.menu", InputConstants.Type.KEYSYM, 344 /* RIGHT SHIFT */,
                KeyMapping.Category.MISC));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("glatvisual", "hud"),
                (graphics, tracker) -> Hud.render(graphics));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Hud.tick(mc);
            Events.tick();
            Particles.tick(mc);
            Buttons.tick(mc);
            Combat.tick(mc);
            Keybinds.tick(mc);
            Visibility.tick(mc);
            while (OPEN_MENU.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new MenuScreen());
            }
        });
    }

    private static void say(String t) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal("[NANO] " + t), false);
    }

    private static void cfgCommand(String args) {
        String[] a = args.split("\\s+", 2);
        String cmd = a[0].toLowerCase(), name = a.length > 1 ? a[1] : "";
        switch (cmd) {
            case "save" -> say(Config.save(name) ? "Конфиг сохранён: " + Config.sanitize(name) : "Укажи имя: !cfg save <имя>");
            case "load" -> say(Config.load(name) ? "Конфиг загружен: " + Config.sanitize(name) : "Нет такого конфига");
            case "delete" -> say(Config.delete(name) ? "Конфиг удалён: " + Config.sanitize(name) : "Нет такого конфига");
            default -> { var l = Config.list(); say(l.isEmpty() ? "Конфигов нет. !cfg save <имя>" : "Конфиги: " + String.join(", ", l)); }
        }
    }
}

package dev.glat.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;

import java.util.ArrayDeque;

/**
 * Кнопки Take all / Put all / Drop all. Срабатывают ТОЛЬКО по нажатию; клики уходят по одному
 * с задержкой Settings.clickDelay (тиков), чтобы не спамить пакетами.
 */
public final class Buttons {
    private record Op(int slot, int button, ClickType type) {}
    private static final ArrayDeque<Op> queue = new ArrayDeque<>();
    private static int containerId = -1, wait;
    public static Button dropBtn;
    private static long confirmUntil;
    private Buttons() {}

    public static boolean isChestLike(AbstractContainerMenu m) { return m instanceof ChestMenu || m instanceof ShulkerBoxMenu; }

    private static void begin(Minecraft mc) { queue.clear(); containerId = mc.player.containerMenu.containerId; wait = 0; }

    public static void takeAll(Minecraft mc) {
        begin(mc);
        var inv = mc.player.getInventory();
        for (Slot s : mc.player.containerMenu.slots)
            if (s.container != inv && s.hasItem()) queue.add(new Op(s.index, 0, ClickType.QUICK_MOVE));
    }

    public static void putAll(Minecraft mc) {
        begin(mc);
        var inv = mc.player.getInventory();
        for (Slot s : mc.player.containerMenu.slots)
            if (s.container == inv && s.getContainerSlot() < 36 && s.hasItem()) queue.add(new Op(s.index, 0, ClickType.QUICK_MOVE));
    }

    private static void dropAll(Minecraft mc) {
        begin(mc);
        var m = mc.player.containerMenu;
        var inv = mc.player.getInventory();
        for (Slot s : m.slots) {
            if (!s.hasItem()) continue;
            boolean mine = s.container == inv;
            if (mine && s.getContainerSlot() >= 36) continue;           // броню и вторую руку не трогаем
            if (!mine && m instanceof InventoryMenu) continue;          // крафт-слоты
            queue.add(new Op(s.index, 1, ClickType.THROW));            // 1 = выкинуть весь стак
        }
    }

    /** Drop all просит подтверждение: первый клик -> "Sure?", второй в течение 3 с -> выполняет. */
    public static void dropPressed(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (confirmUntil > now) { confirmUntil = 0; dropBtn.setMessage(Component.literal("Drop all")); dropAll(mc); }
        else { confirmUntil = now + 3000; dropBtn.setMessage(Component.literal("Sure?")); }
    }

    public static void tick(Minecraft mc) {
        if (dropBtn != null && confirmUntil != 0 && System.currentTimeMillis() > confirmUntil) {
            confirmUntil = 0; dropBtn.setMessage(Component.literal("Drop all"));
        }
        if (queue.isEmpty()) return;
        if (mc.player == null || mc.gameMode == null || !(mc.screen instanceof AbstractContainerScreen)
                || mc.player.containerMenu.containerId != containerId) { queue.clear(); return; }
        if (++wait < Settings.clickDelay) return;
        wait = 0;
        Op o = queue.poll();
        // Если в 26.3 метод переименован, правится только эта строка.
        mc.gameMode.handleInventoryMouseClick(containerId, o.slot(), o.button(), o.type(), mc.player);
    }
}

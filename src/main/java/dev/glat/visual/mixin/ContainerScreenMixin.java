package dev.glat.visual.mixin;

import dev.glat.visual.Buttons;
import dev.glat.visual.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin extends Screen {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected int imageWidth;

    protected ContainerScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void glat$buttons(CallbackInfo ci) {
        if (!Mod.BUTTONS.enabled) return;
        var menu = ((AbstractContainerScreen<?>) (Object) this).getMenu();
        boolean chest = Buttons.isChestLike(menu);
        if (!chest && !(menu instanceof InventoryMenu)) return;

        Minecraft mc = Minecraft.getInstance();
        int x = leftPos + imageWidth + 4, y = topPos;
        if (chest) {
            addRenderableWidget(Button.builder(Component.literal("Take all"), b -> Buttons.takeAll(mc)).bounds(x, y, 58, 18).build());
            y += 20;
            addRenderableWidget(Button.builder(Component.literal("Put all"), b -> Buttons.putAll(mc)).bounds(x, y, 58, 18).build());
            y += 20;
        }
        Buttons.dropBtn = addRenderableWidget(
                Button.builder(Component.literal("Drop all"), b -> Buttons.dropPressed(mc)).bounds(x, y, 58, 18).build());
    }
}

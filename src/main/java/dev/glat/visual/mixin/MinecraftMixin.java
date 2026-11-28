package dev.glat.visual.mixin;

import dev.glat.visual.Mod;
import dev.glat.visual.Visibility;
import dev.glat.visual.NanoScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void glat$glow(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (Mod.GLOW.enabled && Visibility.isVisible(e)) cir.setReturnValue(true);
    }

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen glat$nanoTitle(Screen s) { return NanoScreens.replace(s); }
}

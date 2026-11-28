package dev.glat.visual.mixin;

import dev.glat.visual.Draw;
import dev.glat.visual.Mod;
import dev.glat.visual.Visibility;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void glat$color(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (Mod.GLOW.enabled && Visibility.isVisible(self)) cir.setReturnValue(Draw.accent(0) & 0xFFFFFF);
    }
}

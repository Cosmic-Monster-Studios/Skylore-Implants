package net.messer.augment.mixin;

import net.messer.augment.client.ImplantLayer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** A cape covers back implants, so the chamber view draws the player without one. Cosmetic, so a failed inject is not fatal. */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
    @Inject(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",at=@At("HEAD"),cancellable=true,require=0)
    private void augment$hideInChamber(CallbackInfo ci) {
        if(ImplantLayer.override!=null)ci.cancel();
    }
}

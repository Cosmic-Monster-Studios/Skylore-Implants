package net.messer.augment.mixin;

import net.messer.augment.client.PatientPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Held items poke through the chamber's glass, so whoever is shut in is drawn without them. Cosmetic, so a failed inject is not fatal. */
@Mixin(ItemInHandLayer.class)
public abstract class HeldItemMixin {
    @Inject(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",at=@At("HEAD"),cancellable=true,require=0)
    private void augment$hideInChamber(PoseStack pose,MultiBufferSource buffers,int light,LivingEntity entity,float limbSwing,float limbSwingAmount,float partial,float age,float headYaw,float headPitch,CallbackInfo ci) {
        if(entity instanceof Player p && PatientPose.applies(p))ci.cancel();
    }
}

package net.messer.augment.mixin;

import net.messer.augment.client.SurgeryScene;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Shakes a patient, as freezing does, right after each spark burst. Cosmetic, so a failed inject is not fatal. */
@Mixin(LivingEntityRenderer.class)
public abstract class PatientShakeMixin {
    @Inject(method="isShaking",at=@At("HEAD"),cancellable=true,require=0)
    private void augment$shakeInSurgery(LivingEntity entity,CallbackInfoReturnable<Boolean> cir) {
        if(entity instanceof Player p && SurgeryScene.of(p) instanceof SurgeryScene scene && scene.shaking())cir.setReturnValue(true);
    }
}

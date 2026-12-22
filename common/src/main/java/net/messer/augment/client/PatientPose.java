package net.messer.augment.client;

import net.messer.augment.ChamberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

/**
 * Draws whoever is in a closed chamber upright with hanging arms, even if they hold something or sneak, because
 * that is the body {@link ArmRig} aims at. Only the drawing changes, not the player's pose.
 */
public final class PatientPose {
    /** How far the player being drawn was lifted, in blocks. */
    private static double lifted;
    private PatientPose(){}

    /** For after the renderer has set the model up for this player, which it does anew each time, and before it poses it. */
    public static void before(AbstractClientPlayer player,PlayerRenderer renderer,PoseStack pose){
        lifted=0;
        if(SurgeryScene.of(player)==null&&!ChamberEntity.shutIn(player))return;
        var model=renderer.getModel();
        model.rightArmPose=model.leftArmPose=HumanoidModel.ArmPose.EMPTY;model.crouching=false;
        // Vanilla has already moved a sneaking player down.
        lifted=-renderer.getRenderOffset(player,1).y;pose.translate(0,lifted,0);
    }
    /** For after the player is drawn. The shadow comes next, and belongs on the floor. */
    public static void after(PoseStack pose){pose.translate(0,-lifted,0);}
}

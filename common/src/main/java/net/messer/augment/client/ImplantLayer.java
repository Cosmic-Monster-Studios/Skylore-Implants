package net.messer.augment.client;

import net.messer.augment.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.resources.PlayerSkin;

/**
 * Draws each worn implant on the body part it is installed in. Geometry comes from
 * {@link ImplantModels}, exported by art/implants/implant_art.py as quads already
 * in ModelPart space, so each slot just follows its part's pose. Glowing pixels live in a
 * separate texture drawn again with the full-bright eyes render type.
 */
public final class ImplantLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    /** Arm implants are drawn for 4-wide arms; slim arms are 3 wide with the same inner edge. */
    private static final float SLIM=.75f;
    /** When set, drawn instead of the synced implants. Only the chamber view sets it, around its own draw. */
    public static CompoundTag override;

    public ImplantLayer(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);}

    private ModelPart part(String name){
        var m=getParentModel();
        return switch(name){
            case "head"->m.head; case "body"->m.body;
            case "right_arm"->m.rightArm; case "left_arm"->m.leftArm;
            case "right_leg"->m.rightLeg; default->m.leftLeg;
        };
    }

    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,float limbSwing,float limbSwingAmount,float partial,float age,float yaw,float pitch){
        if(player.isInvisible())return;
        var worn=override!=null?override:ImplantData.worn(player.getUUID());
        var scene=SurgeryScene.of(player);
        // The operated slot shows only what the surgery is doing to it.
        for(String slotId:worn.getAllKeys())if(scene==null||!slotId.equals(scene.slot().id()))draw(pose,buffers,light,player,worn.getString(slotId),slotId,null,1);
        if(scene==null||scene.implant()==null)return;
        // On the screen the player's size is evened out, so there the arms work on a patient of normal size.
        float scale=scene.onScreen()?1:player.getScale();
        var moved=scene.pose(scale);
        if(moved.implantShown())draw(pose,buffers,light,player,scene.implant(),scene.slot().id(),moved,scale);
    }

    /** @param moved where a surgery has the implant, or null if it is simply worn */
    private void draw(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,String id,String slotId,ArmRig.Pose moved,float patientScale){
        var model=ImplantModels.get(id);
        var slot=model==null?null:model.slots().get(slotId);
        if(slot==null)return;
        var part=part(slot.part());
        if(!part.visible)return;
        pose.pushPose();
        if(moved!=null){
            // Chamber pixels to blocks of the player model, which has x and y the other way and is drawn at 15/16 of the player's scale.
            var offset=moved.implantOffset();float unit=1/(.9375f*16*patientScale);
            pose.translate(-offset.x*unit,-offset.y*unit,offset.z*unit);
        }
        part.translateAndRotate(pose);
        if(slot.part().endsWith("_arm")&&player.getSkin().model()==PlayerSkin.Model.SLIM){
            float inner=slot.part().startsWith("right")?1/16f:-1/16f;
            pose.translate(inner,0,0);pose.scale(SLIM,1,1);pose.translate(-inner,0,0);
        }
        float flash=0;
        if(moved!=null){
            var c=slot.center();float s=moved.implantScale();
            pose.translate(c.x,c.y,c.z);pose.scale(s,s,s);pose.translate(-c.x,-c.y,-c.z);
            if(!Minecraft.getInstance().options.hideLightningFlash().get())flash=moved.flash();
        }
        int overlay=LivingEntityRenderer.getOverlayCoords(player,flash);
        draw(pose,buffers.getBuffer(RenderType.entityCutout(model.texture())),slot,light,overlay);
        if(model.glow()!=null)draw(pose,buffers.getBuffer(RenderType.eyes(model.glow())),slot,LightTexture.FULL_BRIGHT,overlay);
        pose.popPose();
    }

    private static void draw(PoseStack pose,VertexConsumer buffer,ImplantModels.Slot slot,int light,int overlay){
        var matrix=pose.last();
        for(var q:slot.quads()){
            float[] uv=q.uv();float[][] tex={{uv[0],uv[3]},{uv[2],uv[3]},{uv[2],uv[1]},{uv[0],uv[1]}};
            // Flipping y into ModelPart space mirrored the Blockbench winding; walk it backwards so front faces survive culling.
            for(int i=3;i>=0;i--){float[] v=q.v()[i];
                buffer.addVertex(matrix.pose(),v[0],v[1],v[2]).setColor(255,255,255,255).setUv(tex[i][0],tex[i][1]).setOverlay(overlay).setLight(light).setNormal(matrix,q.n()[0],q.n()[1],q.n()[2]);}
        }
    }
}

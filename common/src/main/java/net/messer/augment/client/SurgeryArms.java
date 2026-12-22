package net.messer.augment.client;

import net.messer.augment.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.Random;

/**
 * Draws the rails, the two robot arms and their sparks from plain boxes, where {@link ArmRig} says they are.
 * The pose passed in is the chamber's: origin at its bottom center, one block to a unit, the door at -z.
 */
final class SurgeryArms {
    private static final ResourceLocation METAL=ResourceLocation.fromNamespaceAndPath(Augment.ID,"textures/block/chamber_metal.png");
    /** The middle of the texture's brightest plain area, which is this color. */
    private static final float U=.875f,V=.375f,AREA_RED=217/255f,AREA_GREEN=246/255f,AREA_BLUE=250/255f;
    private static final int RAIL=0x2c3642,BODY=0x3e4a58,STEEL=0x96a4b2,JOINT=0xd69636,LAMP=0x64e8d3,FLAME=0xffc878,GLOW=0xfffae1,SPARK=0xffe9a8;
    private static final int SPARKS=12,SPARK_TICKS=6;

    static void draw(PoseStack pose,MultiBufferSource buffers,int light,SurgeryScene scene,float patientScale){
        var rig=scene.pose(patientScale);var b=new Boxes(pose,buffers,light,Math.min(1,3*(1-scene.railsOut())));
        for(int side=-1;side<=1;side+=2)b.rail(side*(6+scene.railShift()),rig.back());
        b.arm(rig.claw(),true,rig.back());b.arm(rig.torch(),false,rig.back());
        // Both arms work from one side when the implant is far off center, which leaves the other side's arm idle.
        if(rig.clawSide()==rig.torchSide()&&!scene.onScreen())b.arm(ArmRig.parked(-rig.clawSide(),rig.back()),true,rig.back());
        float since=scene.sincePulse();
        if(since>=0&&since<SPARK_TICKS)b.sparks(scene,since,rig.torch().hand(),patientScale,rig.back());
        b.done();
    }

    /** One pair of rails with both arms idle. */
    static void drawParked(PoseStack pose,MultiBufferSource buffers,int light,boolean back){
        var b=new Boxes(pose,buffers,light,1);
        for(int side=-1;side<=1;side+=2){b.rail(side*6,back);b.arm(ArmRig.parked(side,back),true,back);}
        b.done();
    }

    /** Sizes and places are in pixels of chamber space. */
    private static final class Boxes {
        private final PoseStack pose;private final VertexConsumer buffer;private final int light,alpha;
        /** @param opacity less than 1 while the rails are far out, so that they fade in and out instead of popping */
        Boxes(PoseStack pose,MultiBufferSource buffers,int light,float opacity){
            this.pose=pose;this.light=light;alpha=(int)(opacity*255);
            buffer=buffers.getBuffer(alpha==255?RenderType.entityCutoutNoCull(METAL):RenderType.entityTranslucent(METAL));
            pose.pushPose();pose.scale(1/16f,1/16f,1/16f);
        }
        void done(){pose.popPose();}

        void rail(float x,boolean back){box(x,15.75f,back?4.5f:-5.4f,.9f,28.5f,.6f,RAIL,false);}
        /** The tool folds into the wrist, so a parked arm looks the same with either. */
        void arm(ArmRig.Arm arm,boolean claw,boolean back){
            Vector3f c=arm.carriage(),e=arm.elbow(),h=arm.hand();
            box(c.x,c.y,c.z,2,2.2f,1.6f,BODY,false);box(c.x,c.y,c.z,.7f,.7f,1.9f,LAMP,true);
            link(c,e);box(e.x,e.y,e.z,1.7f,1.7f,1.7f,JOINT,false);link(e,h);
            float tool=Math.min(1,4*arm.extension());
            // The torch's wrist draws in as its tip comes out, or it would hide the weld.
            box(h.x,h.y,h.z,.8f,claw?2.8f:2.8f-2*tool,.8f,BODY,false);
            if(tool==0)return;
            if(claw)for(int i=-1;i<=1;i+=2)box(h.x,h.y+i*1.3f,h.z,1.8f*tool,.6f*tool,.9f*tool,STEEL,false);
            else box(h.x,h.y,h.z+(back?-.45f:.45f)*tool,.5f*tool,.5f*tool,.9f*tool,FLAME,true); // points at the patient
        }
        /** A rod in a sleeve that covers its first part, so a stretched link looks telescopic. */
        private void link(Vector3f from,Vector3f to){
            var along=new Vector3f(to).sub(from);float length=along.length();
            if(length<1e-3f)return;
            along.div(length);
            var across=new Vector3f(along).cross(0,0,1);
            if(across.lengthSquared()<1e-6f)across.set(1,0,0);
            across.normalize();
            pose.pushPose();pose.translate(from.x,from.y,from.z);
            pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(across,along,new Vector3f(across).cross(along))));
            box(0,length*.275f,0,1.5f,length*.55f,1.5f,BODY,false);box(0,length/2,0,.95f,length,.95f,STEEL,false);
            pose.popPose();
        }
        /** Seeded by the burst's tick, so every frame and every client draws the same ones. */
        void sparks(SurgeryScene scene,float since,Vector3f tip,float patientScale,boolean back){
            box(tip.x,tip.y,tip.z,1.1f,1.1f,1.1f,GLOW,true);
            float burst=scene.ticks()-Surgery.sincePulse(scene.op(),scene.ticks());
            // They fly on from where the tip was, not where it is now.
            var from=new SurgeryScene(scene.op(),scene.slot(),scene.implant(),burst,-1,false,scene.onScreen()).pose(patientScale).torch().hand();
            var random=new Random(Math.round(burst)*0x9E3779B97F4A7C15L);
            float flown=(since+1)*.75f;
            for(int i=0;i<SPARKS;i++){
                float x=from.x+(random.nextFloat()*2-1)*flown,y=from.y+(random.nextFloat()*1.6f-.8f)*flown-.07f*since*since,z=from.z+(back?1:-1)*random.nextFloat()*.35f*flown;
                box(Math.clamp(x,-7,7),Math.clamp(y,1.2f,30),Math.clamp(z,-7,5.8f),.34f,.34f,.34f,SPARK,true);
            }
        }

        /** @param glowing full-bright on every side */
        private void box(float x,float y,float z,float width,float height,float depth,int color,boolean glowing){
            var matrix=pose.last();float[] center={x,y,z},half={width/2,height/2,depth/2};
            // Undo the texture's own color, so parts come out in their tint, or as close to its brightness as the texture allows.
            float r=(color>>16&255)/AREA_RED,g=(color>>8&255)/AREA_GREEN,b=(color&255)/AREA_BLUE,over=Math.max(1,Math.max(r,Math.max(g,b))/255);
            int tint=FastColor.ARGB32.color(alpha,(int)(r/over),(int)(g/over),(int)(b/over));
            for(int axis=0;axis<3;axis++)for(int sign=-1;sign<=1;sign+=2){
                int across=(axis+(sign>0?1:2))%3,up=3-axis-across;
                float[] n=new float[3];
                n[glowing?1:axis]=glowing?1:sign; // entities are lit from above, so a normal pointing up is never shaded
                for(int i=0;i<4;i++){
                    float[] v=center.clone();
                    v[axis]+=sign*half[axis];v[across]+=(i==0||i==3?-1:1)*half[across];v[up]+=(i<2?-1:1)*half[up];
                    buffer.addVertex(matrix.pose(),v[0],v[1],v[2]).setColor(tint).setUv(U,V).setOverlay(OverlayTexture.NO_OVERLAY).setLight(glowing?LightTexture.FULL_BRIGHT:light).setNormal(matrix,n[0],n[1],n[2]);
                }
            }
        }
    }
}

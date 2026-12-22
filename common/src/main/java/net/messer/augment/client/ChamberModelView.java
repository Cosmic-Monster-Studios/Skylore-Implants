package net.messer.augment.client;

import net.messer.augment.BodySlot;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.NonNullList;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/** The player model in the chamber screen: a camera that eases between body parts, drawing a chosen set of implants. */
public final class ChamberModelView {
    private static final long MOVE_MS=350;
    /** Degrees the character turns to show an implant on its back. */
    private static final float TURNED=150;
    /** Height above the feet in blocks, side offset (negative is the player's right), zoom, turn. */
    private float[] from={.95f,0,1,0},to=from;
    private long movedAt;

    /** Null is the full body. Repeating the current target does not restart the move. */
    public void focus(BodySlot slot,boolean turned){
        float[] next={.95f,0,1,turned?TURNED:0};
        if(slot!=null){
            next[0]=slot.height;
            switch(slot){
                case R_EYE,L_EYE,HEAD->next[2]=2.2f;
                case TORSO->next[2]=1.7f;
                case R_ARM->{next[1]=-.34f;next[2]=1.8f;}
                case L_ARM->{next[1]=.34f;next[2]=1.8f;}
                case R_HAND->{next[1]=-.34f;next[2]=1.9f;}
                case L_HAND->{next[1]=.34f;next[2]=1.9f;}
                case R_LEG->{next[1]=-.12f;next[2]=1.7f;}
                case L_LEG->{next[1]=.12f;next[2]=1.7f;}
            }
        }
        if(Arrays.equals(next,to))return;
        from=current();to=next;movedAt=System.currentTimeMillis();
    }

    private float[] current(){
        float t=Mth.clamp((System.currentTimeMillis()-movedAt)/(float)MOVE_MS,0,1);t=t*t*(3-2*t);
        var out=new float[4];
        for(int i=0;i<4;i++)out[i]=Mth.lerp(t,from[i],to[i]);
        return out;
    }

    /** Draws the player clipped to the box, without armor or held items, wearing {@code worn}. Mouse coordinates are absolute. */
    public void render(GuiGraphics g,int x1,int y1,int x2,int y2,float baseScale,float mouseX,float mouseY,LivingEntity player,CompoundTag worn){
        var view=current();float height=view[0],side=view[1],s=baseScale*view[2],turn=view[3];
        float cx=(x1+x2)/2f,cy=(y1+y2)/2f;
        float eyeX=cx-side*Mth.cos(turn*Mth.DEG_TO_RAD)*s,eyeY=cy-(1.62f-height)*s;
        // The mouse follow fades out as the character turns away, so nothing jumps mid-turn.
        float follow=Mth.clamp(1-turn/90,0,1);
        float fx=(float)Math.atan((eyeX-mouseX)/40)*follow,fy=(float)Math.atan((eyeY-mouseY)/40)*follow;

        float bodyRot=player.yBodyRot,yRot=player.getYRot(),xRot=player.getXRot(),headO=player.yHeadRotO,head=player.yHeadRot;
        var override=ImplantLayer.override;
        g.enableScissor(x1,y1,x2,y2);
        g.pose().pushPose();
        var hidden=new ArrayList<Runnable>();
        try{
            // Armor and held items cover implants. The lists are written directly so nothing counts as being equipped.
            if(player instanceof Player p){
                var inventory=p.getInventory();
                for(int i=0;i<inventory.armor.size();i++)hide(inventory.armor,i,hidden);
                hide(inventory.items,inventory.selected,hidden);hide(inventory.offhand,0,hidden);
            }
            // A zoomed model is deep enough to sink behind the panel at vanilla's depth.
            g.pose().translate(0,0,100);
            ImplantLayer.override=worn;
            player.yBodyRot=180+turn+fx*20;player.setYRot(180+turn+fx*40);player.setXRot(-fy*20);
            player.yHeadRot=player.yHeadRotO=player.getYRot();
            Quaternionf camera=Axis.XP.rotationDegrees(fy*20),pose=Axis.ZP.rotation(Mth.PI).mul(camera);
            // Tilt about the focused point, not the feet, so it stays centred.
            Vector3f offset=pose.transform(new Vector3f(0,height*player.getScale(),0)).negate();
            InventoryScreen.renderEntityInInventory(g,eyeX,cy,s/player.getScale(),offset,pose,camera,player);
        }finally{
            player.yBodyRot=bodyRot;player.setYRot(yRot);player.setXRot(xRot);player.yHeadRotO=headO;player.yHeadRot=head;
            ImplantLayer.override=override;
            hidden.forEach(Runnable::run);
            g.pose().popPose();
            g.disableScissor();
        }
    }

    private static void hide(NonNullList<ItemStack> list,int index,List<Runnable> restore){
        var stack=list.set(index,ItemStack.EMPTY);
        restore.add(()->list.set(index,stack));
    }
}

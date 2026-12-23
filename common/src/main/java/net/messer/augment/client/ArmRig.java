package net.messer.augment.client;

import net.messer.augment.Surgery;
import org.joml.Vector3f;

/**
 * Where the two robot arms and the implant are during a surgery, in pixels of chamber space:
 * origin at the block's bottom center, y up, the door at -z, so the player's right is +x.
 * It only computes, so the chamber screen and the world draw the same motion and it can be unit tested.
 */
final class ArmRig {
    /** An implant's box where it is worn on an unscaled player. */
    record Bounds(Vector3f min,Vector3f max,boolean back){}
    /** {@code extension} is 0 when parked and 1 with the hand where it works. */
    record Arm(Vector3f carriage,Vector3f elbow,Vector3f hand,float extension){}
    /**
     * The sides are those of the rails the arms ride, -1 or 1. {@code implantOffset} is from the implant's place
     * on the (patient-scaled) body, and {@code implantScale} is relative to its size there.
     */
    record Pose(boolean back,Arm claw,int clawSide,Arm torch,int torchSide,Vector3f implantOffset,float implantScale,boolean implantShown,float flash){}
    /** The nominal length of each of an arm's two links; they stretch when the elbow is held inside the chamber. */
    private static final float LINK=4.75f;
    /** Aimed at when the implant has no model: a small box on the front of the torso. */
    private static final Bounds NO_MODEL=new Bounds(new Vector3f(-1,17,-3.5f),new Vector3f(1,19,-1.5f),false);

    /** @param ended -1 while running; after that, ticks since it ended, with {@code ticks} held at the moment it did. */
    static Pose pose(Surgery.Op op,Bounds bounds,float ticks,float ended,boolean done,float patientScale){
        var b=bounds==null?NO_MODEL:bounds;
        boolean install=op==Surgery.Op.INSTALL,back=b.back();
        Vector3f min=scaled(b.min(),patientScale),max=scaled(b.max(),patientScale);
        Vector3f c=new Vector3f(min).add(max).mul(.5f),dim=new Vector3f(max).sub(min);

        // Carried small enough to pass in front of the patient, hovering off the face it will sit on.
        float out=back?1:-1,wall=back?6:-7.2f,contact=back?max.z:min.z;
        float gap=Math.abs(wall-contact)-.5f,small=Math.max(.35f,Math.min(1,Math.min(4/Math.max(dim.x,dim.y),gap/dim.z)));
        int clawSide=Math.abs(c.x)>.5f&&c.x<0?-1:1;
        boolean offCenter=Math.abs(c.x)>3;
        int torchSide=offCenter?clawSide:-clawSide;
        var hold=new Vector3f(c.x,c.y,contact+out*(dim.z*small>gap?gap+.2f-dim.z*small/2:dim.z*small/2+.25f));
        var start=new Vector3f(clawSide*4.2f,hold.y+(hold.y>18?-6:6),hold.z);

        float reach=ease(ticks/(install?12:10)),carry=install?ease((ticks-12)/16):1;
        float press=install?ease((ticks-28)/6):1-ease((ticks-26)/10);
        float weld=install?ease((ticks-18)/18):ease(ticks/12)*(1-ease((ticks-26)/10));
        float fold=ease(ended/Surgery.FOLD_TICKS); // 0 while running
        var implant=new Vector3f(start).lerp(hold,carry).lerp(c,press);
        float scale=small+(1-small)*press;

        var grip=clampHand(new Vector3f(Math.clamp(implant.x+clawSide*Math.min(dim.x*scale/2,2.2f),-6.6f,6.6f),implant.y,hold.z));
        var tip=new Vector3f(c.x+torchSide*Math.min(dim.x/2,2)*(offCenter?.2f:1),
            Math.min(28.4f,c.y)+1.6f*weld*(float)Math.sin(.35f*ticks),contact+out*.3f);
        boolean high=c.y>18;
        // On a shared rail the torch stays above the claw, which leaves the top first and returns last.
        float lift=offCenter?3:0;
        var reached=arm(clawSide,grip,reach,-lift,back,high); // the claw before it began to fold
        var claw=arm(clawSide,grip,reach*(1-fold),-lift,back,high);
        var torch=arm(torchSide,tip,weld*(1-fold),lift,back,high);

        boolean refused=ended>=0&&!done,takenAway=install?refused:ended>=0&&done;
        // While the claw unfolds with a new implant, or takes one away, the implant rides in it.
        if(install&&ticks<12)implant.add(reached.hand()).sub(grip);
        if(takenAway)implant.sub(reached.hand()).mul(1-fold).add(claw.hand()); // closer as it shrinks, so no gap opens
        if(install)scale*=ease(ticks/4);
        if(takenAway)scale*=1-fold;
        else if(refused){implant.lerp(c,fold);scale+=(1-scale)*fold;} // a removal that did not happen
        float flash=install&&done&&ended>=0?1-Math.clamp(ended/Surgery.FOLD_TICKS,0,1):0;
        return new Pose(back,claw,clawSide,torch,torchSide,implant.sub(c),scale,bounds!=null&&scale>0,flash);
    }

    /** An idle arm: at the top of its rail, hand beside the carriage and elbow hanging. */
    static Arm parked(int side,boolean back){return arm(side,new Vector3f(),0,0,back,false);}

    /** @param extend 0 parked, 1 with the hand on {@code goal}; {@code lift} is how far above the goal the carriage sits. */
    private static Arm arm(int side,Vector3f goal,float extend,float lift,boolean back,boolean high){
        float railZ=back?4.5f:-5.4f;
        var base=new Vector3f(side*6,Math.clamp(goal.y+lift,6,29),railZ);
        var carriage=new Vector3f(side*6,28,railZ).lerp(base,extend);
        var hand=clampHand(new Vector3f(-side*.9f,0,0).lerp(new Vector3f(goal).sub(base),extend).add(carriage));
        // The elbow bends down and toward the middle of the chamber.
        var span=new Vector3f(hand).sub(carriage);
        float length=span.length();
        var along=new Vector3f(span).div(Math.max(length,1e-3f));
        var bend=new Vector3f(-side,-5,0);
        bend.sub(along.mul(bend.dot(along)));
        if(bend.lengthSquared()>1e-6f)bend.normalize();
        var elbow=bend.mul((float)Math.sqrt(Math.max(0,LINK*LINK-length*length/4))).add(span.mul(.5f)).add(carriage);
        // Held off the walls, and off the patient on their side of it.
        elbow.x=Math.clamp(elbow.x,-6.6f,6.6f);
        elbow.y=Math.clamp(elbow.y,1.6f,29.8f);
        elbow.z=back?Math.clamp(elbow.z,high?3.9f:2.1f,5.6f):Math.clamp(elbow.z,-6.3f,high?-4:-2.1f);
        return new Arm(carriage,elbow,hand,extend);
    }

    private static Vector3f clampHand(Vector3f v){
        return v.set(Math.clamp(v.x,-7,7),Math.clamp(v.y,1.6f,29.8f),Math.clamp(v.z,-7,5.8f));
    }
    /** A scaled patient grows from the floor, which is at y=1, and from the chamber's center axis. */
    private static Vector3f scaled(Vector3f v,float scale){return new Vector3f(v.x*scale,1+(v.y-1)*scale,v.z*scale);}
    static float ease(float t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
}

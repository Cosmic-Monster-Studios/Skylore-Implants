package net.messer.augment.client;

import net.messer.augment.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * One moment of a surgery, as something draws it.
 * @param implant null when unknown; the arms then work without one
 * @param ended -1 while running; after that, ticks since it ended, with {@code ticks} held at the moment it did
 * @param done whether the item moved; false when it was refused or cancelled
 * @param onScreen drawn on the chamber screen, where the rails slide in and out instead of always standing there
 */
public record SurgeryScene(Surgery.Op op,BodySlot slot,String implant,float ticks,float ended,boolean done,boolean onScreen) {
    /** How much further out the rails start and end on the screen, in pixels. */
    private static final float SLIDE=8;
    /** The surgery every player is drawn with on the chamber screen, null for none. Only the chamber view sets it, around its own draw, together with {@link ImplantLayer#override}. */
    public static SurgeryScene override;

    /** The surgery this player is drawn with, or null. In the world that is the one in the chamber around them. */
    public static SurgeryScene of(Player p){
        if(ImplantLayer.override!=null)return override;
        var chamber=ChamberEntity.operatingOn(p.getUUID());
        return chamber!=null&&chamber.holds(p)?in(chamber,Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)):null;
    }
    /** What the arms in this chamber are doing, or null while they are idle. */
    static SurgeryScene in(ChamberEntity chamber,float partial){
        var s=chamber.watched;
        if(!s.active())return null;
        int index=s.implant();
        String implant=index>=0&&index<ImplantCatalog.ALL.size()?ImplantCatalog.ALL.get(index).id():null;
        return new SurgeryScene(s.op(),s.slot(),implant,s.ticks(partial),s.ended(partial),s.done(),false);
    }
    /** Whether the arms at the back of the chamber do it. */
    boolean back(){return implant!=null&&ImplantModels.onBack(implant,slot.id());}

    /** 0 with the rails in place, 1 with them fully out. A surgery that ends early leaves from where its rails are. */
    float railsOut(){return onScreen?Math.max(1-ArmRig.ease(ticks/12),ArmRig.ease(ended/Surgery.FOLD_TICKS)):0;}
    /** How far from their place the rails are, in pixels away from the middle. */
    float railShift(){return SLIDE*railsOut();}

    /** Where the arms and the implant are, moved along with the rails. */
    ArmRig.Pose pose(float patientScale){
        var pose=ArmRig.pose(op,implant==null?null:ImplantModels.bounds(implant,slot.id()),ticks,ended,done,patientScale);
        float shift=railShift();
        if(shift==0)return pose;
        slide(pose.claw(),pose.clawSide()*shift);slide(pose.torch(),pose.torchSide()*shift);
        // A new implant rides in the claw until it is installed; an old one once it is out. Otherwise it is on the body.
        if((op==Surgery.Op.INSTALL)!=(ended>=0&&done))pose.implantOffset().x+=pose.clawSide()*shift;
        return pose;
    }
    private static void slide(ArmRig.Arm arm,float x){arm.carriage().x+=x;arm.elbow().x+=x;arm.hand().x+=x;}

    /** Ticks since the latest spark burst, or -1 before the first. It runs on after the surgery ended. */
    float sincePulse(){
        float since=Surgery.sincePulse(op,ticks);
        // A watcher moves one tick on when the end arrives; a burst on that tick was never reached.
        return since<0||since==0&&ended>=0?-1:since+Math.max(0,ended);
    }
    public boolean shaking(){float since=sincePulse();return since>=0&&since<3;}
}

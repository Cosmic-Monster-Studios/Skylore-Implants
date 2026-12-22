package net.messer.augment.client;
import net.messer.augment.*;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import java.util.List;
import static net.messer.augment.Surgery.Op.*;
import static org.junit.jupiter.api.Assertions.*;

class SurgerySceneTest {
    private static final BodySlot[] SLOTS={BodySlot.TORSO,BodySlot.R_ARM,BodySlot.L_ARM};
    private static String implant(BodySlot slot){return slot==BodySlot.TORSO?"power_core":"cyber_arm";}
    private static SurgeryScene scene(Surgery.Op op,BodySlot slot,float ticks,float ended,boolean done,boolean onScreen){
        return new SurgeryScene(op,slot,implant(slot),ticks,ended,done,onScreen);
    }
    /** From the claw's hand to the implant. */
    private static Vector3f held(SurgeryScene scene){
        var b=ImplantModels.bounds(scene.implant(),scene.slot().id());var pose=scene.pose(1);
        return new Vector3f(b.min()).add(b.max()).mul(.5f).add(pose.implantOffset()).sub(pose.claw().hand());
    }
    private static void near(Vector3f expected,Vector3f actual,String at){assertTrue(expected.distance(actual)<1e-3f,()->at+": expected "+expected+" but was "+actual);}

    @Test void railsStayInPlaceInTheWorld(){
        for(var op:List.of(INSTALL,REMOVE))for(int t=0;t<=Surgery.duration(op);t++){
            var pose=scene(op,BodySlot.TORSO,t,-1,false,false).pose(1);
            assertEquals(0,scene(op,BodySlot.TORSO,t,-1,false,false).railsOut());
            assertEquals(pose.clawSide()*6,pose.claw().carriage().x,1e-4);assertEquals(pose.torchSide()*6,pose.torch().carriage().x,1e-4);
        }
    }
    @Test void railsSlideInAndOutOnTheScreen(){
        for(var slot:SLOTS)for(var op:List.of(INSTALL,REMOVE)){
            int end=Surgery.duration(op);
            for(float[] at:new float[][]{{0,-1,1},{12,-1,0},{end,-1,0},{end,0,0},{end,10,1}}){
                var scene=scene(op,slot,at[0],at[1],true,true);var pose=scene.pose(1);
                assertEquals(at[2],scene.railsOut(),1e-4);
                assertEquals(pose.clawSide()*(6+8*at[2]),pose.claw().carriage().x,1e-3);assertEquals(pose.torchSide()*(6+8*at[2]),pose.torch().carriage().x,1e-3);
            }
        }
    }
    @Test void carriedImplantSlidesWithItsArm(){
        for(var slot:SLOTS){
            var held=held(scene(INSTALL,slot,0,-1,false,true));
            for(float t=0;t<12;t+=.25f)near(held,held(scene(INSTALL,slot,t,-1,false,true)),slot+" tick "+t);
            for(int stop:new int[]{5,20,45,60})slidesAway(INSTALL,slot,stop,false);
            slidesAway(REMOVE,slot,36,true);
        }
    }
    private static void slidesAway(Surgery.Op op,BodySlot slot,int stop,boolean done){
        var held=held(scene(op,slot,stop,0,done,true));
        for(float e=0;e<=10;e+=.25f)near(new Vector3f(held).mul(1-ArmRig.ease(e/10)),held(scene(op,slot,stop,e,done,true)),slot+" "+op+" "+stop+" ended "+e);
    }
    @Test void implantOnTheBodyIgnoresTheRails(){
        for(var slot:SLOTS)for(float e=0;e<=10;e++){
            assertEquals(0,scene(INSTALL,slot,60,e,true,true).pose(1).implantOffset().length(),1e-3);
            assertEquals(0,scene(REMOVE,slot,8,e,false,true).pose(1).implantOffset().length(),1e-3);
        }
        for(var slot:SLOTS)for(int t=0;t<=26;t++)assertEquals(0,scene(REMOVE,slot,t,-1,false,true).pose(1).implantOffset().length(),1e-3);
    }
    @Test void endingNeverJumpsOnTheScreen(){
        for(var slot:SLOTS)for(var op:List.of(INSTALL,REMOVE))for(int t=0;t<=Surgery.duration(op);t++)for(boolean done:new boolean[]{true,false}){
            if(done&&t<Surgery.duration(op))continue;
            var running=scene(op,slot,t,-1,false,true).pose(1);var ended=scene(op,slot,t,0,done,true).pose(1);String at=slot+" "+op+" "+t+" "+done;
            near(running.claw().hand(),ended.claw().hand(),at);near(running.torch().hand(),ended.torch().hand(),at);near(running.implantOffset(),ended.implantOffset(),at);
        }
    }
    @Test void patientShakesForThreeTicksAfterEachBurst(){
        for(float t=0;t<=60;t+=.5f){
            boolean expected=false;for(int burst:new int[]{36,42,48,54})expected|=t>=burst&&t<burst+3;
            assertEquals(expected,scene(INSTALL,BodySlot.TORSO,t,-1,false,true).shaking(),"tick "+t);
        }
        // Stopped one tick after a burst: the shaking dies out instead of lasting while the arms fold.
        assertTrue(scene(INSTALL,BodySlot.TORSO,43,1,false,true).shaking());assertFalse(scene(INSTALL,BodySlot.TORSO,43,2,false,true).shaking());
    }
    @Test void unknownImplantShowsOnlyTheArms(){
        for(var op:List.of(INSTALL,REMOVE))for(float e:new float[]{-1,0,5,10}){
            assertFalse(new SurgeryScene(op,BodySlot.HEAD,null,20,e,false,true).pose(1).implantShown());
            assertFalse(new SurgeryScene(op,BodySlot.HEAD,"no_such_implant",20,e,false,true).pose(1).implantShown());
        }
    }
}

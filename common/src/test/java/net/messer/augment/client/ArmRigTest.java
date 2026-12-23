package net.messer.augment.client;
import net.messer.augment.*;
import net.messer.augment.Surgery.Op;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import java.util.*;
import static net.messer.augment.Surgery.Op.*;
import static org.junit.jupiter.api.Assertions.*;

class ArmRigTest {
    private record Placement(String id,BodySlot slot){ ArmRig.Bounds bounds(){return ImplantModels.bounds(id,slot.id());} }
    private static List<Placement> placements(){
        var out=new ArrayList<Placement>();
        for(var d:ImplantCatalog.ALL)for(var s:BodySlot.values())if(d.fits(s)&&ImplantModels.bounds(d.id(),s.id())!=null)out.add(new Placement(d.id(),s));
        return out;
    }
    /** A surgery seen from its first tick until it ended at {@code stop}, then while the arms fold. */
    private record Run(Op op,float stop,boolean done){}
    private static List<Run> runs(){
        var out=new ArrayList<Run>();
        for(Op op:new Op[]{INSTALL,REMOVE}){
            int end=Surgery.duration(op);
            out.add(new Run(op,end,true));out.add(new Run(op,end,false));
            for(int stop:new int[]{5,20,30,45})if(stop<end)out.add(new Run(op,stop,false));
        }
        return out;
    }
    private interface Check { void accept(String at,ArmRig.Pose previous,ArmRig.Pose pose); }
    /** Every placement and run in steps of {@code step} ticks; the previous pose is null on a run's first step. */
    private static void each(float step,float patientScale,Check check){
        for(var p:placements()){var bounds=p.bounds();for(var r:runs()){
            ArmRig.Pose previous=null;String name=p.id+" "+p.slot+" "+r;
            for(float t=0;t<=r.stop;t+=step){var pose=ArmRig.pose(r.op,bounds,t,-1,false,patientScale);check.accept(name+" tick "+t,previous,pose);previous=pose;}
            for(float e=0;e<=Surgery.FOLD_TICKS;e+=step){var pose=ArmRig.pose(r.op,bounds,r.stop,e,r.done,patientScale);check.accept(name+" ended "+e,previous,pose);previous=pose;}
        }}
    }
    private static void inside(String at,Vector3f v){
        assertTrue(Math.abs(v.x)<=7.2f && v.y>=1 && v.y<=30.5f && v.z>=-7.2f && v.z<=6,()->at+" left the chamber at "+v);
    }
    private static void insideChamber(float patientScale){
        each(1,patientScale,(at,previous,pose)->{
            for(var a:List.of(pose.claw(),pose.torch())){
                inside(at,a.carriage());inside(at,a.elbow());inside(at,a.hand());
                assertTrue(a.hand().distance(a.carriage())<=9.5f,()->at+" reaches "+a.hand().distance(a.carriage()));
            }
        });
    }
    private static void near(Vector3f expected,Vector3f actual,String at){assertTrue(expected.distance(actual)<1e-3f,()->at+": expected "+expected+" but was "+actual);}
    private static void same(ArmRig.Arm expected,ArmRig.Arm actual,String at){
        near(expected.carriage(),actual.carriage(),at);near(expected.elbow(),actual.elbow(),at);near(expected.hand(),actual.hand(),at);
        assertEquals(expected.extension(),actual.extension(),1e-4,at);
    }

    @Test void everyPlacementIsCovered(){assertEquals(59,placements().size());}
    @Test void armsStayInsideTheChamber(){insideChamber(1);}
    @Test void frontElbowsStayBehindTheGlass(){
        // An elbow is drawn as a 1.7 cube, and the door's glass begins at -7.19.
        each(.25f,1,(at,previous,pose)->{
            if(pose.back())return;
            for(var a:List.of(pose.claw(),pose.torch()))assertTrue(a.elbow().z-1.7f/2>=-7.19f,()->at+" elbow in the glass at "+a.elbow());
        });
    }
    @Test void elbowsStayOutOfThePlayer(){
        each(1,1,(at,previous,pose)->{
            for(var a:List.of(pose.claw(),pose.torch())){
                var e=a.elbow();float x=Math.abs(e.x),z=Math.abs(e.z);
                assertFalse(x<3.75f&&z<3.75f&&e.y>23.5f,()->at+" elbow in the head "+e);
                assertFalse(x<7.5f&&z<1.9f&&e.y>12&&e.y<=23.5f,()->at+" elbow in the body "+e);
            }
        });
    }
    @Test void motionHasNoJumps(){
        each(.25f,1,(at,previous,pose)->{
            if(previous==null)return;
            var before=List.of(previous.claw(),previous.torch());var after=List.of(pose.claw(),pose.torch());
            for(int i=0;i<2;i++){
                step(at,before.get(i).carriage(),after.get(i).carriage());step(at,before.get(i).hand(),after.get(i).hand());step(at,before.get(i).elbow(),after.get(i).elbow());
            }
            if(previous.implantShown()&&pose.implantShown())step(at,previous.implantOffset(),pose.implantOffset());
            assertTrue(Math.abs(pose.implantScale()-previous.implantScale())<=.1f,()->at+" scale jumps "+previous.implantScale()+" to "+pose.implantScale());
        });
    }
    private static void step(String at,Vector3f a,Vector3f b){assertTrue(a.distance(b)<=1.5f,()->at+" jumps "+a.distance(b)+" px");}
    @Test void endingStartsFromTheRunningPose(){
        for(var p:placements()){var b=p.bounds();for(Op op:new Op[]{INSTALL,REMOVE})for(int t=0;t<=Surgery.duration(op);t++)for(boolean done:new boolean[]{true,false}){
            var running=ArmRig.pose(op,b,t,-1,false,1);var ended=ArmRig.pose(op,b,t,0,done,1);String at=p+" "+op+" "+t+" "+done;
            same(running.claw(),ended.claw(),at);same(running.torch(),ended.torch(),at);
            near(running.implantOffset(),ended.implantOffset(),at);assertEquals(running.implantScale(),ended.implantScale(),1e-4,at);
            assertEquals(running.implantShown(),ended.implantShown(),at);
        }}
    }
    @Test void installSeatsExactlyOnTheBody(){
        for(var p:placements())for(int t=34;t<=60;t++){
            var pose=ArmRig.pose(INSTALL,p.bounds(),t,-1,false,1);
            assertEquals(0,pose.implantOffset().length(),1e-3,p+" "+t);assertEquals(1,pose.implantScale(),1e-4);assertTrue(pose.implantShown());
        }
    }
    @Test void carriedImplantGrowsInAndShrinksAway(){
        for(var p:placements()){
            assertEquals(0,ArmRig.pose(INSTALL,p.bounds(),0,-1,false,1).implantScale(),1e-4);
            assertEquals(0,ArmRig.pose(REMOVE,p.bounds(),36,10,true,1).implantScale(),1e-4);
        }
    }
    /** Where the implant is from the claw's hand, given its box on the body. */
    private static Vector3f fromHand(ArmRig.Bounds b,ArmRig.Pose pose){
        return new Vector3f(b.min()).add(b.max()).mul(.5f).add(pose.implantOffset()).sub(pose.claw().hand());
    }
    @Test void unfoldingClawCarriesTheImplant(){
        for(var p:placements()){
            var b=p.bounds();var held=fromHand(b,ArmRig.pose(INSTALL,b,0,-1,false,1));
            assertTrue(Math.abs(held.x)<=2.2f+1e-3f && Math.abs(held.y)<1e-3f && Math.abs(held.z)<1e-3f,()->p+" is not in the claw "+held);
            for(float t=0;t<12;t+=.25f)near(held,fromHand(b,ArmRig.pose(INSTALL,b,t,-1,false,1)),p+" tick "+t);
        }
    }
    @Test void implantTakenAwayMovesWithTheClaw(){
        for(var p:placements()){
            for(int stop:new int[]{5,20,30,45,60})movesWithTheClaw(INSTALL,p,stop,false);
            movesWithTheClaw(REMOVE,p,36,true);
        }
    }
    private static void movesWithTheClaw(Op op,Placement p,int stop,boolean done){
        var b=p.bounds();var held=fromHand(b,ArmRig.pose(op,b,stop,0,done,1));
        // It shrinks on the way, and so does its distance from the hand, or a gap would open between them.
        for(float e=0;e<=Surgery.FOLD_TICKS;e+=.25f)near(new Vector3f(held).mul(1-ArmRig.ease(e/Surgery.FOLD_TICKS)),fromHand(b,ArmRig.pose(op,b,stop,e,done,1)),p+" "+op+" "+stop+" ended "+e);
    }
    @Test void carriagesOnOneRailNeverPassEachOther(){
        var shared=new HashSet<String>();
        each(.25f,1,(at,previous,pose)->{
            if(pose.clawSide()!=pose.torchSide())return;
            shared.add(at.substring(0,at.indexOf(" Run")));
            float claw=pose.claw().carriage().y,torch=pose.torch().carriage().y;
            assertTrue(torch>=claw-1e-4f,()->at+" torch at "+torch+" is below the claw at "+claw);
        });
        assertFalse(shared.isEmpty());
    }
    @Test void extensionRunsFromParkedToReached(){
        assertEquals(0,ArmRig.parked(1,false).extension());
        for(var p:placements()){
            assertEquals(1,ArmRig.pose(INSTALL,p.bounds(),40,-1,false,1).claw().extension());assertEquals(1,ArmRig.pose(INSTALL,p.bounds(),40,-1,false,1).torch().extension());
        }
    }
    @Test void clawStaysShortOfTheSideWalls(){
        // The fingers reach .9 further than the hand, and the side windows begin at 7.55.
        each(.25f,1,(at,previous,pose)->assertTrue(Math.abs(pose.claw().hand().x)<=6.6f+1e-4f,()->at+" hand at "+pose.claw().hand()));
    }
    @Test void finishedInstallFlashesOnce(){
        var b=placements().get(0).bounds();
        for(int t=0;t<=60;t++)assertEquals(0,ArmRig.pose(INSTALL,b,t,-1,false,1).flash());
        float last=1;assertEquals(1,ArmRig.pose(INSTALL,b,60,0,true,1).flash(),1e-4);
        for(int e=1;e<=10;e++){float f=ArmRig.pose(INSTALL,b,60,e,true,1).flash();assertTrue(f<last);last=f;}
        assertEquals(0,last,1e-4);
        assertEquals(0,ArmRig.pose(REMOVE,b,36,0,true,1).flash());
    }
    @Test void refusedInstallNeverFlashes(){
        for(var p:placements())for(int stop:new int[]{5,20,30,45,60}){
            float last=1;
            for(float e=0;e<=10;e+=.25f){
                var pose=ArmRig.pose(INSTALL,p.bounds(),stop,e,false,1);assertEquals(0,pose.flash());
                assertTrue(pose.implantScale()<=last+1e-4f,p+" "+stop+" grows at "+e);last=pose.implantScale();
            }
            assertEquals(0,last,1e-4);
        }
    }
    @Test void cancelledRemovalPutsItBack(){
        for(var p:placements())for(int stop:new int[]{30,36}){
            var pose=ArmRig.pose(REMOVE,p.bounds(),stop,10,false,1);
            assertEquals(0,pose.implantOffset().length(),1e-3,p.toString());assertEquals(1,pose.implantScale(),1e-4);assertTrue(pose.implantShown());
        }
    }
    @Test void finishedArmsArePartOfTheParkedPose(){
        for(var p:placements())for(var r:runs()){
            var pose=ArmRig.pose(r.op,p.bounds(),r.stop,10,r.done,1);String at=p+" "+r;
            same(ArmRig.parked(pose.clawSide(),pose.back()),pose.claw(),at);same(ArmRig.parked(pose.torchSide(),pose.back()),pose.torch(),at);
        }
    }
    @Test void scaledPatientsStayInside(){for(float s:new float[]{.25f,.5f,1.5f,4})insideChamber(s);}
    @Test void missingImplantStillAnimates(){
        for(var r:runs()){
            for(int t=0;t<=r.stop;t++)assertFalse(ArmRig.pose(r.op,null,t,-1,false,1).implantShown());
            for(int e=0;e<=10;e++)assertFalse(ArmRig.pose(r.op,null,r.stop,e,r.done,1).implantShown());
        }
        assertNull(ImplantModels.bounds("no_such_implant","head"));
    }
}

package net.messer.augment;
import org.junit.jupiter.api.Test;
import static net.messer.augment.BodySlot.*;
import static net.messer.augment.Surgery.Op.*;
import static org.junit.jupiter.api.Assertions.*;

class WatchedSurgeryTest {
    private static WatchedSurgery install(int elapsed){var w=new WatchedSurgery();w.update(INSTALL,TORSO,7,elapsed,false);return w;}
    private static void end(WatchedSurgery w,boolean done){w.update(NONE,HEAD,0,0,done);}
    private static void tick(WatchedSurgery w,int times){for(int i=0;i<times;i++)w.tick();}

    @Test void countsFromWhereALateWatcherJoins(){
        var w=install(30);assertTrue(w.active());assertEquals(30.5f,w.ticks(.5f));assertEquals(-1,w.ended(.5f));
        w.tick();assertEquals(31,w.ticks(0));assertEquals(INSTALL,w.op());assertEquals(TORSO,w.slot());assertEquals(7,w.implant());
    }
    @Test void repeatedMessageOnlyCorrectsTheCount(){
        var w=install(0);tick(w,20);
        w.update(INSTALL,TORSO,7,20,false);assertEquals(20,w.ticks(0));
        w.update(INSTALL,TORSO,7,23,false);assertEquals(23,w.ticks(0));assertEquals(-1,w.ended(0));w.tick();assertEquals(24,w.ticks(0));
    }
    @Test void waitsAtTheLastTickForTheServer(){
        var w=install(58);tick(w,40);
        assertTrue(w.active());assertEquals(60,w.ticks(.9f));assertEquals(-1,w.ended(.9f));
        end(w,true);w.tick();assertEquals(0,w.ended(0));assertTrue(w.done());
    }
    @Test void foldsOnceAfterTheEnd(){
        var w=install(59);w.tick();end(w,true);w.tick();
        // The door's own block update repeats the message, and never changes how it ended.
        for(int e=0;e<Surgery.FOLD_TICKS;e++){assertTrue(w.active());assertEquals(e+.5f,w.ended(.5f));assertEquals(60,w.ticks(.5f));assertTrue(w.done());end(w,e%2==0);w.tick();}
        assertFalse(w.active());end(w,true);w.tick();assertFalse(w.active());
    }
    @Test void cancelStopsWithoutAJump(){
        var w=install(20);end(w,false);
        assertEquals(20.75f,w.ticks(.75f));assertEquals(-1,w.ended(.75f)); // the frames already on their way to tick 21
        w.tick();assertEquals(21,w.ticks(0));assertEquals(21,w.ticks(.75f));assertEquals(0,w.ended(0));assertFalse(w.done());
    }
    @Test void finishedSurgeryEndsOnItsLastTickEvenIfThisClientIsBehind(){
        var w=install(50);end(w,true);w.tick();assertEquals(60,w.ticks(.5f));assertEquals(.5f,w.ended(.5f));
        w=new WatchedSurgery();w.update(REMOVE,HEAD,3,20,true);end(w,true);w.tick();assertEquals(36,w.ticks(0));
    }
    @Test void refusedAtTheLastTickIsNotDone(){var w=install(60);end(w,false);w.tick();assertEquals(60,w.ticks(0));assertEquals(0,w.ended(0));assertFalse(w.done());}
    @Test void firstSeenIdleStaysIdle(){
        for(boolean done:new boolean[]{true,false}){var w=new WatchedSurgery();end(w,done);assertFalse(w.active());w.tick();assertFalse(w.active());}
    }
    @Test void newSurgeryReplacesAFoldingOne(){
        for(int folded:new int[]{0,1,5}){ // 0: before the end was even counted
            var w=install(60);end(w,true);tick(w,folded);
            w.update(REMOVE,HEAD,3,0,true);
            assertEquals(REMOVE,w.op());assertEquals(HEAD,w.slot());assertEquals(3,w.implant());assertEquals(0,w.ticks(0));assertEquals(-1,w.ended(0));
            w.tick();assertEquals(1,w.ticks(0));assertEquals(-1,w.ended(0));
        }
    }
}

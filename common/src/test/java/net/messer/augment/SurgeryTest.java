package net.messer.augment;
import net.messer.augment.Surgery.Event;
import org.junit.jupiter.api.Test;
import static net.messer.augment.BodySlot.*;
import static net.messer.augment.Surgery.Event.*;
import static net.messer.augment.Surgery.Op.*;
import static org.junit.jupiter.api.Assertions.*;

class SurgeryTest {
    @Test void installPulsesThenFinishesOnce(){
        var s=new Surgery();assertTrue(s.start(INSTALL,TORSO,7));int pulses=0,done=0;
        for(int i=1;i<=60;i++){var e=s.tick();if(e==PULSE)pulses++;if(e==DONE){done++;assertEquals(40,i);}}
        assertEquals(4,pulses);assertEquals(1,done);assertEquals(7,s.implant());assertEquals(TORSO,s.slot());assertTrue(s.busy());
    }
    @Test void removalFinishesAtTwentyTicks(){var s=new Surgery();s.start(REMOVE,HEAD,0);for(int i=1;i<20;i++)assertNotEquals(DONE,s.tick());assertEquals(DONE,s.tick());}
    @Test void secondStartIsRefused(){var s=new Surgery();s.start(INSTALL,TORSO,7);assertFalse(s.start(REMOVE,HEAD,0));assertEquals(INSTALL,s.op());assertEquals(7,s.implant());}
    @Test void clearCancels(){var s=new Surgery();s.start(INSTALL,TORSO,7);s.tick();s.clear();assertFalse(s.busy());assertEquals(Event.NONE,s.tick());assertEquals(0,s.elapsed());assertTrue(s.start(REMOVE,HEAD,0));}
    @Test void idleSurgeryIgnoresTicksAndStartingNothing(){var s=new Surgery();assertEquals(Event.NONE,s.tick());assertEquals(0,s.elapsed());assertFalse(s.start(Surgery.Op.NONE,HEAD,0));assertFalse(s.busy());}
}

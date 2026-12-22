package net.messer.augment;
import net.messer.augment.Surgery.Event;
import org.junit.jupiter.api.Test;
import java.util.*;
import static net.messer.augment.BodySlot.*;
import static net.messer.augment.Surgery.Event.*;
import static net.messer.augment.Surgery.Op.*;
import static net.messer.augment.Surgery.sincePulse;
import static org.junit.jupiter.api.Assertions.*;

class SurgeryTest {
    @Test void installPulsesThenFinishesOnce(){
        var s=new Surgery();assertTrue(s.start(INSTALL,TORSO,7));var pulses=new ArrayList<Integer>();int done=0;
        for(int i=1;i<=60;i++){var e=s.tick();if(e==PULSE)pulses.add(i);if(e==DONE){done++;assertEquals(60,i);}}
        assertEquals(List.of(36,42,48,54),pulses);assertEquals(1,done);assertEquals(7,s.implant());assertEquals(TORSO,s.slot());assertTrue(s.busy());
    }
    @Test void removalPulsesThenFinishes(){
        var s=new Surgery();s.start(REMOVE,HEAD,0);var pulses=new ArrayList<Integer>();
        for(int i=1;i<36;i++){var e=s.tick();assertNotEquals(DONE,e);assertNotEquals(SEAT,e);if(e==PULSE)pulses.add(i);}
        assertEquals(DONE,s.tick());assertEquals(List.of(12,18,24),pulses);
    }
    @Test void implantSeatsOnceDuringAnInstall(){
        var s=new Surgery();s.start(INSTALL,TORSO,7);var seats=new ArrayList<Integer>();
        for(int i=1;i<=60;i++)if(s.tick()==SEAT)seats.add(i);
        assertEquals(List.of(34),seats);
    }
    @Test void sincePulseCountsFromTheLatestBurst(){
        assertEquals(-1,sincePulse(INSTALL,35.9f));assertEquals(0,sincePulse(INSTALL,36));assertEquals(2.5f,sincePulse(INSTALL,44.5f),1e-4);
        assertEquals(-1,sincePulse(REMOVE,11));assertEquals(6,sincePulse(REMOVE,30));assertEquals(-1,sincePulse(Surgery.Op.NONE,50));
    }
    @Test void secondStartIsRefused(){var s=new Surgery();s.start(INSTALL,TORSO,7);assertFalse(s.start(REMOVE,HEAD,0));assertEquals(INSTALL,s.op());assertEquals(7,s.implant());}
    @Test void clearCancels(){var s=new Surgery();s.start(INSTALL,TORSO,7);s.tick();s.clear();assertFalse(s.busy());assertEquals(Event.NONE,s.tick());assertEquals(0,s.elapsed());assertTrue(s.start(REMOVE,HEAD,0));}
    @Test void idleSurgeryIgnoresTicksAndStartingNothing(){var s=new Surgery();assertEquals(Event.NONE,s.tick());assertEquals(0,s.elapsed());assertFalse(s.start(Surgery.Op.NONE,HEAD,0));assertFalse(s.busy());}
}

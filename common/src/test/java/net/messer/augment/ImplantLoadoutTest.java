package net.messer.augment;
import java.util.*;
import org.junit.jupiter.api.Test;
import static net.messer.augment.BodySlot.*;
import static net.messer.augment.ImplantLoadout.*;
import static org.junit.jupiter.api.Assertions.*;

class ImplantLoadoutTest {
    static Map<BodySlot,String> of(Object... kv){var m=new EnumMap<BodySlot,String>(BodySlot.class);for(int i=0;i<kv.length;i+=2)m.put((BodySlot)kv[i],(String)kv[i+1]);return m;}
    /** Draws 16: over the base supply of 12. */
    static Map<BodySlot,String> heavy(){return of(R_EYE,"bio_optic_eye",L_EYE,"bio_optic_eye",R_ARM,"cyber_arm",L_ARM,"cyber_arm",R_HAND,"cybernetic_hand",L_HAND,"cybernetic_hand",R_LEG,"hyper_legs",L_LEG,"hyper_legs");}

    @Test void everyInstallableImplantHasAPowerRole(){for(var d:ImplantCatalog.ALL)if(!d.placeholder())assertTrue(d.power()>0||d.supply()>0,d.id());}
    @Test void hungriestLoadoutDraws22(){int n=0;for(var s:BodySlot.values())n+=ImplantCatalog.ALL.stream().filter(d->d.fits(s)).mapToInt(d->d.power()).max().orElse(0);assertEquals(22,n);}
    @Test void coresRaiseSupply(){assertEquals(12,supply(of()));assertEquals(18,supply(of(TORSO,"power_core")));assertEquals(15,supply(of(TORSO,"techno_core")));}
    @Test void installStopsAtTheLimit(){
        var m=of(HEAD,"cyber_brain",R_EYE,"bio_optic_eye",L_EYE,"bio_optic_eye",R_ARM,"cyber_arm",L_ARM,"cyber_arm");
        assertEquals(10,draw(m));assertTrue(canInstall(m,TORSO,"nano_skin"));assertFalse(canInstall(m,TORSO,"nano_bloodstream"));assertEquals(5,m.size());
    }
    @Test void overloadedLoadoutTakesOnlyFreeImplants(){assertFalse(stable(heavy()));assertFalse(canInstall(heavy(),HEAD,"mech_jaw"));assertTrue(canInstall(heavy(),TORSO,"techno_core"));}
    @Test void removingTheCoreOverloads(){var m=heavy();m.put(TORSO,"power_core");assertTrue(stable(m));m.remove(TORSO);assertFalse(stable(m));}
    @Test void pairNeedsBothSides(){assertFalse(pair(of(R_LEG,"hyper_legs"),"hyper_legs"));assertTrue(pair(of(R_LEG,"hyper_legs",L_LEG,"hyper_legs"),"hyper_legs"));}
    @Test void armAndLegAreNotAPair(){assertFalse(pair(of(R_ARM,"mech_tendons",L_LEG,"mech_tendons"),"mech_tendons"));}
    @Test void bonusesPauseWhileOverloaded(){assertFalse(pair(heavy(),"hyper_legs"));}
    @Test void setAcceptsEitherAlternative(){
        assertTrue(complete(of(HEAD,"nano_processor",R_LEG,"nano_weave_muscle",TORSO,"nano_skin"),ImplantSet.NANO));
        assertTrue(complete(of(HEAD,"nano_processor",R_LEG,"nano_weave_muscle",TORSO,"nano_bloodstream"),ImplantSet.NANO));
        assertFalse(complete(of(HEAD,"nano_processor",TORSO,"nano_skin"),ImplantSet.NANO));
    }
    @Test void setIdsExist(){for(var s:ImplantSet.values())for(var any:s.needs)for(var id:any)assertNotNull(ImplantCatalog.find(id),id);}
    @Test void unknownIdDrawsNothing(){assertEquals(0,draw(of(HEAD,"gone")));}
}

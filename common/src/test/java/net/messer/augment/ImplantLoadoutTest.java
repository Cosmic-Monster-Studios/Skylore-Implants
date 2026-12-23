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
    static void assertNeedsEvery(ImplantSet set,Map<BodySlot,String> worn){
        assertTrue(complete(worn,set),set+" "+worn);
        for(var s:worn.keySet()){var less=new EnumMap<>(worn);less.remove(s);assertFalse(complete(less,set),set+" without "+worn.get(s));}
    }
    @Test void everySetNeedsAllItsMembers(){
        assertNeedsEvery(ImplantSet.NANO,of(HEAD,"nano_processor",R_LEG,"nano_weave_muscle",TORSO,"nano_skin"));
        assertNeedsEvery(ImplantSet.CYBER,of(HEAD,"cyber_brain",R_ARM,"cyber_arm",R_HAND,"cybernetic_hand"));
        assertNeedsEvery(ImplantSet.PULSE,of(TORSO,"impulse_booster",R_ARM,"plasma_pulse_arm",R_HAND,"pulse_wrist"));
        assertNeedsEvery(ImplantSet.PULSE,of(TORSO,"pulse_enhancer",R_ARM,"plasma_pulse_arm",R_HAND,"pulse_wrist"));
    }
    @Test void setsPauseWhileOverloaded(){
        var m=of(HEAD,"cyber_brain",R_ARM,"cyber_arm",R_HAND,"cybernetic_hand",R_EYE,"bio_optic_eye",L_EYE,"bio_optic_eye",R_LEG,"hyper_legs");
        assertEquals(12,draw(m));assertTrue(complete(m,ImplantSet.CYBER));
        m.put(L_LEG,"hyper_legs");assertFalse(complete(m,ImplantSet.CYBER));
    }
    @Test void everyBodyPartPairs(){
        assertTrue(pair(of(R_EYE,"bio_optic_eye",L_EYE,"bio_optic_eye"),"bio_optic_eye"));
        assertTrue(pair(of(R_ARM,"servo_motor_arm",L_ARM,"servo_motor_arm"),"servo_motor_arm"));
        assertTrue(pair(of(R_HAND,"pulse_wrist",L_HAND,"pulse_wrist"),"pulse_wrist"));
        assertTrue(pair(of(R_LEG,"hyper_legs",L_LEG,"hyper_legs"),"hyper_legs"));
    }
    static void costs(Map<String,String> into,int power,int supply,String ids){for(var id:ids.split(" "))into.put(id,power+"/"+supply);}
    /** Copied from the Design in the power plan, not from implants.json, so a wrong value there shows up. */
    @Test void drawAndSupplyMatchTheDesign(){
        var want=new TreeMap<String,String>();
        costs(want,0,6,"power_core");costs(want,0,3,"techno_core");costs(want,0,0,"cortex_connector");
        costs(want,1,0,"augment_brain_chip giga_ear mech_jaw mind_link virtual_assistant_node augmented_nervous_system "
            +"bio_feedback_system energy_converter hyper_vision_lens holo_display_arm mech_tendons pulse_wrist");
        costs(want,2,0,"cyber_brain data_hub neural_interface quantum_interface sensory_module augment_shield bio_skeleton "
            +"cybernetic_spine impulse_booster nano_skin pulse_enhancer synthetic_heart synthetic_lungs bio_optic_eye digital_retina "
            +"optic_enhancer cyber_arm hydraulic_limbs nano_weave_muscle plasma_pulse_arm servo_motor_arm cybernetic_hand hyper_legs");
        costs(want,3,0,"nano_processor nano_bloodstream");
        var got=new TreeMap<String,String>();
        for(var d:ImplantCatalog.ALL)got.put(d.id(),d.power()+"/"+d.supply());
        assertEquals(want,got);
    }
    @Test void exactlyTheBonusImplantsHavePairText(){
        var want=Set.of("bio_optic_eye","digital_retina","hyper_vision_lens","optic_enhancer","holo_display_arm","hydraulic_limbs",
            "mech_tendons","nano_weave_muscle","plasma_pulse_arm","servo_motor_arm","pulse_wrist","hyper_legs");
        var got=new TreeSet<String>();
        for(var d:ImplantCatalog.ALL)if(d.pair()!=null&&!d.pair().isBlank())got.add(d.id());
        assertEquals(new TreeSet<>(want),got);
    }
    @Test void setIdsExist(){for(var s:ImplantSet.values())for(var any:s.needs)for(var id:any)assertNotNull(ImplantCatalog.find(id),id);}
    @Test void unknownIdDrawsNothing(){assertEquals(0,draw(of(HEAD,"gone")));}
}

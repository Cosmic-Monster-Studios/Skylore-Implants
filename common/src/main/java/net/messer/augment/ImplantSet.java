package net.messer.augment;
import java.util.*;
/** Themed sets: each entry of needs is one requirement, met by any ID in it. */
public enum ImplantSet {
    NANO("Nanotech","+2 armor",Set.of("nano_processor"),Set.of("nano_weave_muscle"),Set.of("nano_skin","nano_bloodstream")),
    CYBER("Cyber Frame","+10% mining speed",Set.of("cyber_brain"),Set.of("cyber_arm"),Set.of("cybernetic_hand")),
    PULSE("Pulse Network","+10% attack speed",Set.of("impulse_booster","pulse_enhancer"),Set.of("plasma_pulse_arm"),Set.of("pulse_wrist"));
    public final String label, bonus;
    public final List<Set<String>> needs;
    @SafeVarargs ImplantSet(String label,String bonus,Set<String>... needs) { this.label=label; this.bonus=bonus; this.needs=List.of(needs); }
}

# Power Budget and Set Bonuses Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make implant choices matter: every implant draws power from a limited supply, and matching pairs or themed sets earn a small bonus.

**Architecture:** Costs live in `implants.json` and are read by `ImplantCatalog`. A new Minecraft-free class, `ImplantLoadout`, does all the arithmetic on a `Map<BodySlot,String>`, so it can be unit tested. The chamber menu enforces the limit on the server; the screen only displays it. `ImplantEffects` and the NeoForge event handlers read bonuses through two helpers.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.248, ModDevGradle 2.0.147, JUnit 5.

**Spec:** the Design section below.

**Order:** implement this before `2026-12-21-chamber-surgery.md`.

## Design

### Power rules

- Base supply is **12**. Power Core adds **6**, Techno Core adds **3**. Both are torso implants, so only one can be worn.
- An install is allowed when the total draw afterwards is no more than the supply afterwards. An implant that draws 0 is always allowed.
- **Installed implants never switch off.** Players already over the limit when they update keep every effect. They can remove implants freely, but cannot install anything that draws power until they fit.
- Removal is always allowed, including removing a Power Core that leaves the player over the limit.
- Pair and set bonuses are paused while over the limit. This is the only penalty.

Filling every slot with its hungriest implant draws 22. With a Power Core the other nine slots can draw up to 19 against a supply of 18. So the base supply runs about six typical implants, and even a Power Core cannot run the maximum.

| Draw | Implants |
|---|---|
| 0 | power_core (supply +6), techno_core (supply +3), cortex_connector (placeholder) |
| 1 | augment_brain_chip, giga_ear, mech_jaw, mind_link, virtual_assistant_node, augmented_nervous_system, bio_feedback_system, energy_converter, hyper_vision_lens, holo_display_arm, mech_tendons, pulse_wrist |
| 2 | cyber_brain, data_hub, neural_interface, quantum_interface, sensory_module, augment_shield, bio_skeleton, cybernetic_spine, impulse_booster, nano_skin, pulse_enhancer, synthetic_heart, synthetic_lungs, bio_optic_eye, digital_retina, optic_enhancer, cyber_arm, hydraulic_limbs, nano_weave_muscle, plasma_pulse_arm, servo_motor_arm, cybernetic_hand, hyper_legs |
| 3 | nano_processor, nano_bloodstream |

### Pair bonuses

A pair is the same implant in the right and left slot of one body part. One arm plus one leg is not a pair. Two pairs of the same implant (both arms and both legs) give the bonus once. Cyber Arm and Cybernetic Hand already stack per limb and get no pair bonus.

| Implant | Now | With a pair | Text for `pair` in JSON |
|---|---|---|---|
| bio_optic_eye | Night Vision | also immune to Blindness and Darkness | `Immune to Blindness and Darkness.` |
| digital_retina | 16 blocks | 24 blocks | `Range increases to 24 blocks.` |
| hyper_vision_lens | FOV x0.22 | FOV x0.12 | `Stronger zoom.` |
| optic_enhancer | chests, barrels, spawners | also ender chests and shulker boxes | `Also reveals ender chests and shulker boxes.` |
| holo_display_arm | name and health | also armor points | `Also shows the target's armor.` |
| hydraulic_limbs | +0.5 reach | +0.75 reach | `Reach bonus increases to 0.75 blocks.` |
| mech_tendons | +10% mining, +15% swim | +15% mining, +25% swim | `Bonuses increase to 15% mining and 25% swim speed.` |
| nano_weave_muscle | 25% knockback resistance | 35% | `Knockback resistance increases to 35%.` |
| plasma_pulse_arm | 2 s fire | 4 s fire | `Burn lasts 4 seconds.` |
| servo_motor_arm | shield disabled 100 ticks | 160 ticks | `Shields stay disabled for 8 seconds.` |
| pulse_wrist | 15% faster draw | 25% faster draw | `Bows and crossbows draw 25% faster.` |
| hyper_legs | +20% speed | +30% speed | `Movement speed bonus increases to 30%.` |

### Themed sets

| Set | Needs | Bonus |
|---|---|---|
| NANO "Nanotech" | nano_processor, nano_weave_muscle, and nano_skin or nano_bloodstream | +2 armor |
| CYBER "Cyber Frame" | cyber_brain, cyber_arm, cybernetic_hand | +10% mining speed |
| PULSE "Pulse Network" | impulse_booster or pulse_enhancer, plasma_pulse_arm, pulse_wrist | +10% attack speed |

The cheapest complete sets draw 7, 6 and 5, so each fits the base supply.

## Global Constraints

- Minecraft 1.21.1, NeoForge 21.1.x, Java 21. No new mod dependency.
- `common/` gains no new loader imports; loader-only services go through `Platform`.
- Keep registry namespace `augment`, item IDs, slot IDs, saved-data name `augment_implants` and existing attribute modifier IDs.
- Menu buttons travel as a signed byte: stay below 128. Keep `0-9` select, `10-19` remove, `32+index` install.
- The order of `implants.json` is part of the menu protocol: do not reorder it.
- **Build access:** Gradle needs `maven.neoforged.net` plus Mojang's download hosts (expected: `piston-meta.mojang.com`, `piston-data.mojang.com`, `libraries.minecraft.net`). The cloud environment blocked the first of these on 2026-12-21. Run on a computer with access, or allow the hosts first.

## Review Focus

1. A saved player is already over 12: all effects still work and any implant can be removed (Task 1 `overloadedLoadout...`, Task 4 manual check).
2. Removing a Power Core leaves the player over the limit: bonuses pause, nothing is lost or dropped except the returned core (Task 1, Task 4).
3. A modified client sends an install button while over the limit: the server refuses and keeps the item (Task 2 server check).
4. The same implant in one arm and one leg: no pair bonus (Task 1 `armAndLegAreNotAPair`).
5. A saved implant ID no longer exists in the catalog: it counts as 0 draw and does not crash (Task 1 `unknownIdDrawsNothing`).

---

### Task 1: Power data and loadout arithmetic

**Files:**
- Modify: `neoforge/build.gradle`, `common/src/main/resources/assets/augment/implants.json`, `common/src/main/java/net/messer/augment/ImplantCatalog.java`
- Create: `common/src/main/java/net/messer/augment/ImplantLoadout.java`, `common/src/main/java/net/messer/augment/ImplantSet.java`
- Test: `common/src/test/java/net/messer/augment/ImplantLoadoutTest.java`

**Interfaces (produced):**
- `ImplantCatalog.Definition(String id,String name,String description,List<String> slots,String source,int power,int supply,String pair)`; `pair` is null when there is no bonus
- `enum ImplantSet { NANO, CYBER, PULSE }` with `String label`, `String bonus`, `List<Set<String>> needs` (one entry per requirement; any ID in the entry satisfies it)
- `ImplantLoadout.BASE_SUPPLY = 12`
- `static int draw(Map<BodySlot,String>)`, `static int supply(Map<BodySlot,String>)`
- `static boolean stable(Map<BodySlot,String>)`: draw <= supply
- `static boolean canInstall(Map<BodySlot,String>,BodySlot,String id)`: power only; does not check fit, occupancy or ownership; does not modify the map
- `static boolean pair(Map<BodySlot,String>,String id)`, `static boolean complete(Map<BodySlot,String>,ImplantSet)`: both false when not stable

`ImplantLoadout` and `ImplantSet` import no Minecraft classes.

- [ ] **Step 1: Set up tests.** In `neoforge/build.gradle`, add `sourceSets.test.java.srcDirs += rootProject.file('common/src/test/java')`; add `unitTest { enable(); testedMod = mods.augment }` inside `neoForge`, after `mods`; add JUnit (`org.junit.jupiter:junit-jupiter:5.10.2`, and `org.junit.platform:junit-platform-launcher` as `testRuntimeOnly`), `repositories { mavenCentral() }` if absent, and `test { useJUnitPlatform() }`.

- [ ] **Step 2: Write the failing tests.**

```java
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
```

- [ ] **Step 3: Run `./gradlew :neoforge:test`.** Expected: compilation fails because `ImplantLoadout` is missing.
- [ ] **Step 4: Implement.** Add the `power`, `supply` and `pair` values from the Design tables to `implants.json`, leaving out zero or absent values (Gson fills 0 or null). Add the record fields, `ImplantSet` and `ImplantLoadout`.
- [ ] **Step 5: Run `./gradlew :neoforge:test`.** Expected: 12 tests pass.
- [ ] **Step 6: Commit** `Add implant power and set arithmetic`.

### Task 2: Enforce and show power in the chamber

**Files:** Modify `ImplantData.java`, `ChamberMenu.java`, `Augment.java`, `client/ChamberScreen.java`

**Interfaces:**
- Consumes: everything from Task 1.
- Produces: `static Map<BodySlot,String> ImplantData.loadout(Player)`, built from each slot tag's `id` string without decoding the stack, on either side; `Map<BodySlot,String> ChamberMenu.loadout()`, built from the synced `implants` data.

- [ ] **Step 1: Server check.** In `clickMenuButton`, extend the existing install refusal with `!ImplantLoadout.canInstall(ImplantData.loadout(p),s,d.id())`, before the item is taken.
- [ ] **Step 2: Meter.** Right-align `POWER <draw> / <supply>` in the header at `y+11`, with a 2 px bar at `y+24` as wide as the text. Colors: `0xff64e8d3` normally, `0xffffc857` when full, `0xffff6b6b` over the limit. When over, replace the footer hint with `Over power limit: bonuses paused. Remove implants to install more.`
- [ ] **Step 3: List rows.** Append `  |  <n> power` to the "In inventory" line, or `  |  +<n> supply` for cores. Draw it in `0xffff6b6b` when power is what blocks the install. `containerTick` also requires `canInstall`.
- [ ] **Step 4: Tooltips.** On both the item and chamber tooltips add `Power: <n>` or `Power supply: +<n>`; `Pair: <pair text>` when present; and `<label> set: <bonus>` for each set that includes the implant. Build the lines in one shared `static List<Component> Augment.powerLines(Definition)`.
- [ ] **Step 5: Run `./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL.
- [ ] **Step 6: Check in game** with `./gradlew :neoforge:runClient`: fill to 12, confirm the next Install button is disabled, then install a Power Core and confirm it is enabled. For the server check, temporarily remove the client-side `canInstall` condition, click Install while full, confirm that the item stays in the inventory, then restore the condition.
- [ ] **Step 7: Commit** `Limit implants by power in the chamber`.

### Task 3: Apply pair and set bonuses

**Files:** Modify `ImplantEffects.java`, `neoforge/.../AugmentNeoForge.java`, `neoforge/.../AugmentClient.java`

**Interfaces (produced):** `static boolean ImplantEffects.pair(Player,String id)` and `static boolean ImplantEffects.set(Player,ImplantSet)`, both delegating to `ImplantLoadout` with `ImplantData.loadout(p)`.

- [ ] **Step 1: Common effects** in `ImplantEffects`:
  - `attributes`: `legs` .3 with a pair; `structure` uses .35 for the Nano Weave part; `skin` adds 2 for NANO on top of Nano Skin; `impulse` adds .1 for PULSE.
  - `mining`: Mech Tendons .15 with a pair; add .1 for CYBER.
  - `melee`: ignite for 4 seconds with a Plasma pair; 160-tick shield cooldown with a Servo pair.
  - `tick`: Digital Retina range 24 (box and squared distance); Optic Enhancer adds `EnderChestBlock` and `ShulkerBoxBlock`; Bio Optic pair removes `BLINDNESS` and `DARKNESS`.
- [ ] **Step 2: NeoForge handlers:** Hydraulic reach .75 without changing the .4 step height; Tendons swim .25; Pulse Wrist divisor .75; Servo cooldown 160 in `shield` as well as in `melee`; in `poison`, also reject `BLINDNESS` and `DARKNESS` for a Bio Optic pair.
- [ ] **Step 3: Client:** zoom multiplier .12 with a Hyper Vision pair; Holo Display appends `  <n> armor` from `target.getArmorValue()` with a pair.
- [ ] **Step 4: Run `./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL, tests still pass.
- [ ] **Step 5: Check in game** with `/attribute @s <attribute> get`, comparing each value with no implant, one, and a pair. Expected factors: movement speed x1.2 then x1.3; block interaction range +0.5 then +0.75; knockback resistance 0.25 then 0.35. Complete NANO with Nano Skin and expect armor 4. Run `/effect give @s blindness` with a Bio Optic pair and expect it to be refused. Fire a bow with one Pulse Wrist, then two.
- [ ] **Step 6: Commit** `Add pair and set bonuses`.

### Task 4: Existing worlds, docs and version

**Files:** Modify `docs/IMPLANTS.md`, `README.md`, `docs/VERIFICATION.md`, root `build.gradle` (version `0.3.0`)

- [ ] **Step 1: Test an old save.** In version 0.2.0, install a loadout that draws more than 12 and save. Open the world in the new build. Expected: all implants still installed and working, meter red, bonuses paused, removal works. Remove implants until it fits and confirm that bonuses return.
- [ ] **Step 2: Test a dedicated server** with `./gradlew :neoforge:runServer`. Expected: it starts with no client-class errors, and a joining client sees the correct meter.
- [ ] **Step 3: Update docs.** Add Power and Pair columns, the sets table and the over-limit rule to `IMPLANTS.md`. Correct its line saying that duplicated implants activate once. Update the README usage notes and jar name. Record only the checks actually run in `VERIFICATION.md`.
- [ ] **Step 4: Commit** `Document implant power and set bonuses`.

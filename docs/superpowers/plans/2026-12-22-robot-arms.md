# Robot Arm Surgery Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Two robot arms carry each implant in, press it onto the body and weld it, both on the chamber screen and in the world, where other players see it through the glass.

**Architecture:** `ArmRig` is pure maths: from the operation, the elapsed ticks and the implant's bounds it returns where both arms, the implant and the sparks are. `SurgeryArms` draws that. The chamber screen and the chamber's block renderer both use the same two classes; the screen reads the already synced menu values, the world reads new data synced by `ChamberEntity`.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.248, JOML, JUnit 5.

**Spec:** the Design section below. Storyboard, drawn from the same formulas: `2026-12-22-robot-arms.png`. It fixes proportions and motion, not final shading.

![Storyboard](2026-12-22-robot-arms.png)

**Depends on:** `2026-12-21-chamber-surgery.md`, version 0.3.0.

## Approaches considered

1. **Arms computed in code (chosen).** One set of formulas aims at any implant. A prototype ran them for all 59 implant placements, both operations and every tick: nothing leaves the chamber, no elbow enters the player, and no joint moves more than 1 px per quarter tick.
2. **Hand-made Blockbench animations.** The most artistic control, but it needs separate animations for many body positions, and either a new dependency or a new animation player.
3. **Arms on the chamber screen only.** Less work, but other players would still see almost nothing.

## Design

### Timeline

Install takes **60 ticks (3 s)**, removal **36 ticks (1.8 s)**. The arms then fold away for **10 more ticks**; the item has already moved, but the chamber's buttons stay disabled until they are folded.

| Install, ticks | What happens |
|---|---|
| 0-12 | the claw arm unfolds, already holding the implant |
| 12-28 | it carries the implant to the body part |
| 28-34 | it presses the implant on; it grows to full size and seats at 34 |
| 18-60 | the torch arm swings in, then welds from 36, with sparks at 36, 42, 48, 54 |
| 60 | the server installs it: chime, and the implant flashes white, fading over 10 ticks |

| Removal, ticks | What happens |
|---|---|
| 0-10 | the claw arm reaches the implant |
| 0-26 | the torch arm swings in, then cuts from 12, with sparks at 12, 18, 24 |
| 26-36 | the torch swings away while the claw pulls the implant off as it shrinks |
| 36 | the server removes it; the claw carries it away |

- For 3 ticks after each spark burst the character shakes.
- During surgery the character looks straight ahead instead of at the mouse.
- **Refused at the end, or cancelled, during an install:** no flash; the claw takes the implant back, shrinking to nothing as the arms fold.
- **Cancelled or refused removal:** the implant settles back onto the body over the 10 ticks.
- If the chamber is broken or unloaded, everything disappears at once.

| Moment | Sound | Volume / pitch |
|---|---|---|
| Start | `PISTON_EXTEND` (unchanged) | .4 / 1.6 |
| Implant seats (install, 34) | `IRON_TRAPDOOR_CLOSE` | .4 / 1.4 |
| Each spark burst | `GRINDSTONE_USE` (unchanged) | .25 / 1.8 |
| Finished | `BEACON_POWER_SELECT` (unchanged) | .5 / 1.5 |
| Cancelled or refused | `PISTON_CONTRACT` (unchanged) | .4 / .8 |

The server's `ELECTRIC_SPARK` particles are removed. The door glass writes depth and is drawn before particles, so it hides them. Sparks are drawn with the arms instead, before the glass.

### Where the arms are

Units are pixels (1/16 block) in **chamber space**: origin at the block's bottom center, y up, the door at -z. The player faces the door, so their right side is +x. A model-part point (x, y, z) becomes `(-x*.9375, 1+(24-y)*.9375, z*.9375)`, after adding the part's vanilla rest pivot: head and body (0,0,0), right_arm (-5,2,0), left_arm (5,2,0), right_leg (-1.9,12,0), left_leg (1.9,12,0). The model files store vertices in blocks, so multiply them by 16 first.

- Four rails run up the corners at x = ±6: z = -5.4 in front and 4.5 at the back. Each carries one arm. The front pair works on front implants, the back pair on back implants (existing `onBack` rule).
- An idle arm is parked at y = 28 with its hand beside its carriage and its elbow hanging down. Idle arms are visible in the world at all times.
- The claw takes the side nearest the implant (+x if it is within .5 of the center). The torch takes the other side. If the implant is more than 3 px off center, both use the near side, the torch 3 px above it and the claw 3 px below, so that their carriages never pass each other on the rail.
- Both arm links are nominally 4.75 px and telescope: the elbow is clamped inside the chamber and each link is drawn at whatever length results.
- An implant is carried at reduced size, because the gap in front of the face is under 3 px. It grows to full size as it is pressed on.

```java
// b = bounds; out = back?1:-1; railZ = back?4.5:-5.4; wall = back?6:-7.2; contact = back?b.max.z:b.min.z; c = center; dim = size
// ease(t) = smoothstep of t clamped to 0..1; near = c.x>=0?1:-1; side = |c.x|>3
gap   = |wall-contact|-.5;   small = max(.35, min(1, 4/max(dim.x,dim.y), gap/dim.z))
claw  = |c.x|>.5?near:1;     torch = side?claw:-claw
hold  = (c.x, c.y, contact+out*(dim.z*small>gap ? gap+.2-dim.z*small/2 : dim.z*small/2+.25))
start = (claw*4.2, hold.y+(hold.y>18?-6:6), hold.z)
// install: reach=ease(T/12) carry=ease((T-12)/16) press=ease((T-28)/6)     weld=ease((T-18)/18)
// removal: reach=ease(T/10) carry=1               press=1-ease((T-26)/10)  weld=ease(T/12)*(1-ease((T-26)/10))
implant = lerp(press, lerp(carry,start,hold), c);   scale = small+(1-small)*press
grip  = (clamp(implant.x+claw*min(dim.x*scale/2,2.2),-6.6,6.6), implant.y, hold.z)
tip   = (c.x+torch*min(dim.x/2,2)*(side?.2:1), min(28.4,c.y)+1.6*weld*sin(.35*T), contact+out*.3)
// arm(side, goal, ext, dy): ext = reach (claw) or weld (torch), each times 1-ease(ended/10); dy = side?(torch 3, claw -3):0
base  = (side*6, clamp(goal.y+dy,6,29), railZ);   carriage = lerp(ext, (side*6,28,railZ), base)
hand  = carriage + lerp(ext, (-side*.9,0,0), goal-base)
d = hand-carriage; u = d/|d|; hint = (-side,-5,0); w = normalize(hint-u*dot(hint,u))
elbow = carriage + d/2 + w*sqrt(max(0,4.75²-|d|²/4))
elbow clamped to x ±6.6, y 1.6..29.8, z front -6.3..(c.y>18?-4:-2.1), z back (c.y>18?3.9:2.1)..5.6
// while the claw is unfolding (install, T<12): implant = clawHand-(grip-implant)
// while it carries it off after the end: implant = clawHand+(implant-clawHand at the end)*(1-ease(ended/10))
```

### What they look like

Everything is boxes textured with a plain area of `chamber_metal.png` and tinted; no new texture files.

| Part | Size (px) | Tint |
|---|---|---|
| Rail | .9 x 28.5 x .6 | `2c3642` |
| Carriage | 2 x 2.2 x 1.6, with a .7 full-bright light `64e8d3` | `3e4a58` |
| Link: sleeve over rod | sleeve 1.5 thick over 55% of the link, rod .95 | `3e4a58`, `96a4b2` |
| Elbow | 1.7 cube | `d69636` |
| Claw | two 1.8 x .6 x .9 fingers, 2.6 apart, on a .8 x 2.8 x .8 palm | `96a4b2`, `3e4a58` |
| Torch | a .5 thick, .9 long, full-bright tip on a .8 x .8 x .8 wrist | `ffc878`, `3e4a58` |
| Sparks | a 1.1 glow at the tip for 6 ticks after each burst, and 12 cubes of .34 flying out and falling | `fffae1`, `ffe9a8` |

- Tools fold into the wrist: the claw's fingers and the torch's tip grow out over the first quarter of the arm's extension (size = min(1, 4*ext)). The torch's wrist is .8 x 2.8 x .8 when folded, like the claw's palm, so every parked arm looks the same.
- The flash uses the white overlay that creepers use. It is skipped when the vanilla **Hide Lightning Flashes** option is on.
- On the chamber screen the rails slide in from 8 px further out during the first 12 ticks and leave the same way. The arms are not drawn there while idle. The view zooms to 80% of the normal focus zoom so both arms fit, and turns 20 degrees for front implants (150 for the back, as now).
- The scan line, status text and progress bar stay. The flat sparks on the screen are replaced by the ones above.

### In the world

- When the chamber screen opens, the server turns the player to face the door, looking level. Otherwise their arms poke through the glass and the robot arms miss. While the door is closed, the client eases the body of whoever stands inside and looks within 50 degrees of the door to face it too.
- `ChamberEntity` syncs the running surgery to everyone who can see the chamber, including players who arrive midway. It is never written to disk.
- The client counts ticks itself between updates and never passes the last tick until the server says how it ended.
- If the patient is more than 1 block from the chamber's center, for example teleported away, the implant is no longer drawn by the animation. The arms still fold.

## Global Constraints

- Minecraft 1.21.1, NeoForge 21.1.x, Java 21. No new dependency, sound files or texture files.
- `common/` gains no new loader imports; client classes stay under `client/` and are never referenced from server code.
- Items still move only on the last tick, after every check runs again. The animation never decides an outcome.
- Button numbers and the 14 synced menu values keep their meaning and order.
- Version 0.4.0. The network version becomes `"3"`, because the timings on both sides must match.
- Anything set for a draw (`ImplantLayer.override`, `SurgeryScene.override`, player rotations, armor) is restored in `finally`.

## Files

Paths in the tasks are relative to `common/src/main/java/net/messer/augment/`. `AugmentNeoForge.java` and `AugmentClient.java` are in `neoforge/src/main/java/net/messer/augment/neoforge/`, tests in `common/src/test/java/net/messer/augment/`, `augment.mixins.json` in `common/src/main/resources/`.

## Review Focus

1. Someone walks up or logs in halfway through a surgery: the arms appear at the right moment of the animation (Task 4 check).
2. The player closes the screen, dies, disconnects or breaks the chamber at any tick: nobody is left seeing a floating implant or stuck arms (Tasks 3 and 4 checks).
3. The item vanishes during an install, for example through `/clear`: no flash, and the claw takes the implant away (Task 2 `refusedInstallNeverFlashes`, Task 4 check).
4. The player has been shrunk or enlarged with the `scale` attribute, or wears armor: arms stay inside the chamber and nothing crashes (Task 2 `scaledPatientsStayInside`, Task 4 check).
5. The implant has no model, or its index is -1: the arms run without an implant and nothing crashes (Task 2 `missingImplantStillAnimates`).

---

### Task 1: Surgery timeline

**Files:** Modify `Surgery.java`, `ChamberMenu.java`; Test `SurgeryTest.java`

**Interfaces (produced):**
- `Event { NONE, SEAT, PULSE, DONE }`; `duration(Op)`: 0, 60, 36
- `static final int FOLD_TICKS=10`
- `static float sincePulse(Op op,float ticks)`: ticks since the latest spark burst, or -1 before the first

- [ ] **Step 1: Update the tests.** `installPulsesThenFinishesOnce` expects DONE at 60 and PULSE at exactly 36, 42, 48, 54; `removalFinishesAtTwentyTicks` becomes `removalPulsesThenFinishes`, with DONE at 36 and PULSE at 12, 18, 24. Add:

```java
@Test void implantSeatsOnceDuringAnInstall(){
    var s=new Surgery();s.start(INSTALL,TORSO,7);var seats=new ArrayList<Integer>();
    for(int i=1;i<=60;i++)if(s.tick()==SEAT)seats.add(i);
    assertEquals(List.of(34),seats);
}
@Test void sincePulseCountsFromTheLatestBurst(){
    assertEquals(-1,sincePulse(INSTALL,35.9f));assertEquals(0,sincePulse(INSTALL,36));assertEquals(2.5f,sincePulse(INSTALL,44.5f),1e-4);
    assertEquals(-1,sincePulse(REMOVE,11));assertEquals(6,sincePulse(REMOVE,30));assertEquals(-1,sincePulse(NONE,50));
}
```

- [ ] **Step 2: Run `sh ./gradlew :neoforge:test`.** Expected: compilation fails on `SEAT` and `sincePulse`.
- [ ] **Step 3: Implement** the timeline in `Surgery`. In `ChamberMenu.tickSurgery`, play the seat sound on SEAT and remove the particles.
- [ ] **Step 4: Run the tests again.** Expected: all pass.
- [ ] **Step 5: Commit** `Retime surgery for the robot arms`.

### Task 2: Arm maths

**Files:**
- Create: `client/ImplantModels.java` (the model records and loader, moved out of `ImplantLayer`), `client/ArmRig.java`
- Modify: `client/ImplantLayer.java`
- Test: `common/src/test/java/net/messer/augment/client/ArmRigTest.java`

**Interfaces (produced):**
- `ImplantModels.get(String id)`: `Model` or null; `static boolean onBack(String id,String slotId)`; `static ArmRig.Bounds bounds(String id,String slotId)`: chamber space, or null without a model
- `ArmRig`, using only JOML and `Surgery.Op`:
  - `record Bounds(Vector3f min,Vector3f max,boolean back)`
  - `record Arm(Vector3f carriage,Vector3f elbow,Vector3f hand,float extension)`
  - `record Pose(boolean back,Arm claw,int clawSide,Arm torch,int torchSide,Vector3f implantOffset,float implantScale,boolean implantShown,float flash)`; `implantOffset` is measured from the implant's place on the body
  - `static Pose pose(Surgery.Op op,Bounds bounds,float ticks,float ended,boolean done,float patientScale)`; `ended` is -1 while running, then 0 to 10
  - `static Arm parked(int side,boolean back)`
- Null bounds use a 2 px cube at the torso's front (0, 18, -2.5) with `implantShown` false. `patientScale` multiplies height above the floor and distances from the center axis; hands are then clamped to x ±7, y 1.6..29.8, z -7..5.8.

- [ ] **Step 1: Write the failing tests.** `placements()` lists every catalog implant and slot that has a model.

```java
@Test void everyPlacementIsCovered(){assertEquals(59,placements().size());}
@Test void armsStayInsideTheChamber(){ /* every placement, both ops, every tick 0..duration, then ended 0..10 with done true and false,
    plus cancels started at ticks 5, 20, 30 and 45:
    carriage, elbow and hand within x ±7.2, y 1..30.5, z -7.2..6; |hand-carriage| <= 9.5 */ }
@Test void elbowsStayOutOfThePlayer(){ /* same loop: no elbow with |x|<3.75,|z|<3.75,y>23.5, nor with |x|<7.5,|z|<1.9,12<y<=23.5 */ }
@Test void motionHasNoJumps(){ /* same loop in .25 tick steps: no carriage, hand, elbow or shown implant moves more than 1.5 px per step, and scale no more than .1 */ }
@Test void installSeatsExactlyOnTheBody(){ /* ticks 34..60: implantOffset length < 1e-3, scale 1, shown */ }
@Test void finishedInstallFlashesOnce(){ /* done: flash 1 at ended 0, falling to 0 at 10; always 0 before the end */ }
@Test void refusedInstallNeverFlashes(){ /* done=false: flash 0 throughout, implantScale falls to 0 at ended 10 */ }
@Test void cancelledRemovalPutsItBack(){ /* ended from tick 30, done=false: offset 0 and scale 1 at ended 10 */ }
@Test void finishedArmsArePartOfTheParkedPose(){ /* ended 10: both arms equal parked(side,back) within 1e-3 */ }
@Test void scaledPatientsStayInside(){ /* armsStayInsideTheChamber's bounds with patientScale .25, .5, 1.5 and 4 */ }
@Test void missingImplantStillAnimates(){ /* null bounds: no exception over both timelines, implantShown false */ }
```

- [ ] **Step 2: Run the tests.** Expected: compilation fails on `ArmRig`.
- [ ] **Step 3: Implement** from the Design formulas. If `motionHasNoJumps` fails where a cancel starts, blend from the pose at the moment it ended; do not loosen the limit.
- [ ] **Step 4: Run `sh ./gradlew :neoforge:build`.** Expected: all tests pass. Open the chamber once and confirm implants still draw as before.
- [ ] **Step 5: Commit** `Add the robot arm maths`.

### Task 3: Arms on the chamber screen

**Files:**
- Create: `client/SurgeryScene.java`, `client/SurgeryArms.java`, `mixin/PatientShakeMixin.java`
- Modify: `client/ChamberScreen.java`, `client/ChamberModelView.java`, `client/ImplantLayer.java`, `augment.mixins.json` (`client` list)

**Interfaces:**
- Consumes: `ArmRig`, `ImplantModels.bounds`, `Surgery.sincePulse`, `Surgery.FOLD_TICKS`
- Produces:
  - `record SurgeryScene(Surgery.Op op,BodySlot slot,String implant,float ticks,float ended,boolean done,boolean onScreen)` with `ArmRig.Pose pose(float patientScale)`; `implant` is null when unknown
  - `static SurgeryScene SurgeryScene.override`; `static SurgeryScene SurgeryScene.of(Player p)`: the override if set, otherwise null until Task 4
  - `static void SurgeryArms.draw(PoseStack pose,MultiBufferSource buffers,int light,SurgeryScene scene,float patientScale)`, in chamber space divided by 16; the scene's `onScreen` decides whether the rails slide
  - `static void SurgeryArms.drawParked(PoseStack pose,MultiBufferSource buffers,int light,boolean back)`

- [ ] **Step 1: Draw the arms** in `SurgeryArms`, as in the Design tables. Sparks use a random seed taken from the burst's tick, so every client and frame agrees.
- [ ] **Step 2: Move the operated implant.** `ImplantLayer` asks `SurgeryScene.of(player)`. In the operated slot it draws the scene's implant with the pose's offset, scale (about the implant's center) and flash, or nothing when it is not shown. Offsets convert to model-part axes: x and y change sign and all are divided by .9375 x 16.
- [ ] **Step 3: Use it on the screen.** `ChamberScreen` builds the scene from the synced values and its smoothed ticks. After the operation returns to 0 it keeps the scene for `FOLD_TICKS`, with `done` true if the slot now matches the operation's goal. `updateButtons` treats that time as busy. `ChamberModelView.render` takes the scene, sets `SurgeryScene.override` around the draw, eases the mouse follow to 0, applies the 80% zoom and 20 degree turn, and draws the arms after the player with the same transform, turned by the body rotation. Remove `sparks`.
- [ ] **Step 4: Shake.** `PatientShakeMixin` makes `LivingEntityRenderer.isShaking` return true for a player whose scene has `sincePulse` in 0..3. Use `require=0`, like `CapeLayerMixin`.
- [ ] **Step 5: Run `sh ./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 6: Check in game** with frame sequences, at GUI scales 2 and 4: install and remove Power Core (chest), Cybernetic Spine (back), a Bio Optic Eye, Cyber Arm on both sides with a wide and a slim skin, and Hyper Legs. Expected: it matches the storyboard, nothing draws outside the panel, and text stays readable over the arms. Then run `clear Tester` mid-install (no flash, buttons recover) and press Escape at about 1 s.
- [ ] **Step 7: Commit** `Show robot arms on the chamber screen`.

### Task 4: Arms in the world

**Files:** Modify `ChamberEntity.java`, `ChamberMenu.java`, `client/ChamberRenderer.java`, `client/SurgeryScene.java`, `AugmentClient.java`

**Interfaces (produced):**
- `void ChamberEntity.beginSurgery(ServerPlayer p,Surgery s)`, `void ChamberEntity.endSurgery(boolean done)`: server side; each calls `sendBlockUpdated`
- `getUpdateTag` adds a `surgery` compound: `op`, `slot`, `elapsed`, `done` (bytes), `implant` (short), `patient` (UUID). It is always present, because an empty tag is ignored by the client. `saveAdditional` stays empty.
- Client side: `loadAdditional` reads it; `ChamberEntity.tick` advances it; `static ChamberEntity ChamberEntity.operatingOn(UUID)` returns the chamber working on that player, or null once it is removed or folded. `SurgeryScene.of` uses it when there is no override, and returns null for a player more than 1 block from that chamber's center.

- [ ] **Step 1: Sync.** `ChamberMenu` calls `beginSurgery` when an operation starts, `endSurgery(result)` on DONE, and `endSurgery(false)` in `removed` before the chamber is released. Ending twice does nothing.
- [ ] **Step 2: Face the door.** Just before opening the menu, `ChamberEntity.openMenu` teleports the player to the same spot with yaw `FACING.toYRot()` and pitch 0. While the door is closed, the client eases that player's `yBodyRot` to the same yaw.
- [ ] **Step 3: Draw.** `ChamberRenderer` draws the arms before the chamber's own quads, so that the glass does not hide them. Pairs not in use are drawn parked. Clear the client's list of operating chambers in `AugmentClient.logout`.
- [ ] **Step 4: Run `sh ./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 5: Check in game with a second player outside:**
  - install and removal from the front, and from the side window for a back implant; sparks visible at every burst
  - all four chamber directions
  - the second player joins, or is teleported in from far away, at about tick 30: the arms are at the right moment
  - Escape, `/kill` and disconnect at about ticks 10, 30 and 50, and `/clear`: the arms fold, no implant remains
  - `/tp` the patient 20 blocks away mid-install: no implant floats beside them
  - break the chamber mid-surgery: everything disappears
  - patient with `minecraft:generic.scale` .5 and 1.5, and in full diamond armor
  - restart the server mid-surgery: the chamber opens, the arms are parked, one copy of the implant exists
- [ ] **Step 6: Commit** `Show robot arms in the world`.

### Task 5: Docs and version

**Files:** Modify root `build.gradle` (version `0.4.0`), `AugmentNeoForge.java`, `README.md`, `docs/VERIFICATION.md`, `docs/PORTING.md`

- [ ] **Step 1: Version.** Set 0.4.0 and network version `"3"`; add surgery timings to the comment that says when to raise it.
- [ ] **Step 2: Docs.** README: new times, what the arms do, jar name. PORTING: 60 and 36 ticks, the chamber's synced surgery data, the shake mixin. VERIFICATION: a 0.4.0 section with only the checks actually run and what was not verified; the external Marionette suite must now wait 70 ticks after an install and 46 after a removal before the buttons work again.
- [ ] **Step 3: Load the packaged jar** on a server and a client, install one implant, and confirm that the 0.3.0 jar is refused at login.
- [ ] **Step 4: Run `sh ./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL and `skylore-implants-neoforge-0.4.0+1.21.1.jar`.
- [ ] **Step 5: Commit** `Document robot arm surgery`.

# Chamber Surgery Sequence Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn instant, silent installs into a short surgery with sound, sparks and a scan line, a camera that moves to the chosen body part, and a preview of each implant on the player.

**Architecture:** The server owns a small `Surgery` timer inside `ChamberMenu`, ticked by `ChamberEntity`, and syncs three values to the screen. Items move only when the timer finishes. On the client, `ChamberModelView` draws and aims the player model, and `ImplantLayer` accepts a temporary set of implants to draw in place of the synced one.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.248, JUnit 5 (set up by the power plan).

**Spec:** the Design section below.

**Depends on:** `2026-12-21-power-and-set-bonuses.md`.

## Design

### Surgery

- Install takes **40 ticks (2 s)**; removal takes **20 ticks (1 s)**.
- Clicking Install checks everything, then starts the timer. The item stays in the inventory until the end, when every check runs again and the change is made in one step.
- Closing the screen, dying or leaving the chamber cancels it. Nothing is consumed and nothing changes.
- While it runs, the server refuses every other chamber button and the screen disables them. Escape and Finish & exit still work.

Sounds are vanilla, played at the chamber so that nearby players hear them:

| Moment | Sound | Volume / pitch |
|---|---|---|
| Start | `PISTON_EXTEND` | .4 / 1.6 |
| Every 8 ticks | `GRINDSTONE_USE` | .25 / 1.8 |
| Finished | `BEACON_POWER_SELECT` | .5 / 1.5 |
| Cancelled, or refused at the end | `PISTON_CONTRACT` | .4 / .8 |

Each 8-tick pulse also sends 12 `ELECTRIC_SPARK` particles (.35 horizontal spread) at the body part's height, for people watching from outside.

### Camera

The view opens on the full body. Clicking a body slot moves to that part; clicking the selected slot again returns to the full body. Moves ease over 350 ms.

| Slot | Height above feet (blocks) | Side offset | Zoom |
|---|---|---|---|
| Full body | .95 | 0 | 1 |
| Head, eyes | 1.6 | 0 | 2.2 |
| Torso | 1.15 | 0 | 1.7 |
| Right / left arm | 1.15 | -.34 / +.34 | 1.8 |
| Right / left hand | .8 | -.34 / +.34 | 1.9 |
| Right / left leg | .4 | -.12 / +.12 | 1.7 |

Eight implants sit on the back, such as Cybernetic Spine, Nano Processor and Sensory Module. For these the character turns 150 degrees during preview and surgery. "On the back" means that the average Z of the implant's quads in that slot is above 1.5/16. While turned, the character does not follow the mouse.

### Preview

Hovering over a list row, including its Install button, shows that implant in the selected slot with a `PREVIEW` label, even if the player doesn't own it or can't power it. It temporarily replaces whatever is in that slot. The implant being installed stays visible throughout the surgery. The chamber view hides worn armor and elytra, because armor covers implants.

The preview exists only in this client's chamber screen. It is never sent to the server and never appears in the world.

## Global Constraints

- Minecraft 1.21.1, NeoForge 21.1.x, Java 21. No new mod dependency, no new sound files.
- `common/` gains no new loader imports; client classes stay under `client/` and are never referenced from server code.
- Existing button numbers do not change. The new synced values go **after** the existing 10, so existing test scripts still read the same indexes.
- The same build hosts as the power plan are required, plus Minecraft's asset host for `runClient`.

## Review Focus

1. The player presses Escape halfway through: the item is still in the inventory and the slot is unchanged (Task 1 test, Task 2 check).
2. The item disappears during surgery, for example through `/clear`: it ends as cancelled, with no free implant (Task 2 check).
3. The player double-clicks Install, or a modified client sends extra buttons: one item is used, one implant is installed (Task 1 `secondStartIsRefused`, Task 2).
4. The player dies or disconnects during surgery: the chamber opens and nothing is lost or duplicated (Task 2 check).
5. Drawing the preview throws an error: armor and implants are restored, because both are reset in `finally` (Task 3).

---

### Task 1: Surgery timer

**Files:**
- Create: `common/src/main/java/net/messer/augment/Surgery.java`
- Test: `common/src/test/java/net/messer/augment/SurgeryTest.java`

**Interfaces (produced):** `final class Surgery`, with no Minecraft imports:
- `enum Op { NONE, INSTALL, REMOVE }`, `enum Event { NONE, PULSE, DONE }`
- `static int duration(Op)`: 0, 40, 20
- `boolean start(Op,BodySlot,int implantIndex)`: false when already busy
- `Event tick()`: PULSE every 8 ticks; DONE on the last tick, which wins over PULSE. After DONE the fields stay readable, and further ticks return NONE, until `clear()`
- `void clear()`, `boolean busy()`, `Op op()`, `BodySlot slot()`, `int implant()`, `int elapsed()`

- [ ] **Step 1: Write the failing tests.**

```java
class SurgeryTest {
    @Test void installPulsesThenFinishesOnce(){
        var s=new Surgery();assertTrue(s.start(INSTALL,TORSO,7));int pulses=0,done=0;
        for(int i=1;i<=60;i++){var e=s.tick();if(e==PULSE)pulses++;if(e==DONE){done++;assertEquals(40,i);}}
        assertEquals(4,pulses);assertEquals(1,done);assertEquals(7,s.implant());assertEquals(TORSO,s.slot());assertTrue(s.busy());
    }
    @Test void removalFinishesAtTwentyTicks(){var s=new Surgery();s.start(REMOVE,HEAD,0);for(int i=1;i<20;i++)assertNotEquals(DONE,s.tick());assertEquals(DONE,s.tick());}
    @Test void secondStartIsRefused(){var s=new Surgery();s.start(INSTALL,TORSO,7);assertFalse(s.start(REMOVE,HEAD,0));assertEquals(INSTALL,s.op());assertEquals(7,s.implant());}
    @Test void clearCancels(){var s=new Surgery();s.start(INSTALL,TORSO,7);s.tick();s.clear();assertFalse(s.busy());assertEquals(Event.NONE,s.tick());assertEquals(0,s.elapsed());assertTrue(s.start(REMOVE,HEAD,0));}
}
```

- [ ] **Step 2: Run `./gradlew :neoforge:test`.** Expected: compilation fails because `Surgery` is missing.
- [ ] **Step 3: Implement `Surgery`.**
- [ ] **Step 4: Run `./gradlew :neoforge:test`.** Expected: all pass.
- [ ] **Step 5: Commit** `Add the surgery timer`.

### Task 2: Run surgery on the server

**Files:** Modify `ChamberMenu.java`, `ChamberEntity.java`

**Interfaces:**
- Consumes: `Surgery`, `ImplantLoadout.canInstall`, `ImplantData.loadout`.
- Produces: `ChamberMenu.surgery`, a 3-value `ContainerData` holding op ordinal, slot ordinal and elapsed ticks, added after `implants`; `void ChamberMenu.tickSurgery(ServerPlayer)`.

- [ ] **Step 1: Split check from change.** Extract `private int installSource(ServerPlayer,BodySlot,Definition)`, which returns the inventory index, or -1 if fit, occupancy, power or ownership fails. Install buttons call it, then `start`. Remove buttons check that the slot is occupied, then `start`. All buttons, slot selection included, return false while busy.
- [ ] **Step 2: Finish.** `tickSurgery` advances the timer, updates the synced values and plays pulse effects. On DONE it checks again, applies the existing install or remove code using the slot and implant recorded in `Surgery`, plays the finished or refused sound, then clears.
- [ ] **Step 3: Tick and cancel.** In `ChamberEntity.tick`, after the release check and `openMenu`, call `tickSurgery` when the occupant's menu is a `ChamberMenu` whose `pos` is this chamber. In `ChamberMenu.removed`, on the server, clear a busy surgery and play the cancel sound before releasing the chamber.
- [ ] **Step 4: Run `./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Check in game.** Install and remove once each, and confirm that a full inventory still drops the removed implant. Then test each interruption below. Expected each time: exactly one copy of the implant exists, and the chamber opens if the player left.
  - Escape at about 1 second
  - `/clear` from the server console during an install
  - `/kill` during an install, with `keepInventory` on
  - disconnect during an install, then rejoin
  - double-click Install with two copies carried (one installed, one left)
- [ ] **Step 6: Commit** `Run implant installs as timed surgery`.

### Task 3: Camera and preview

**Files:**
- Create: `common/src/main/java/net/messer/augment/client/ChamberModelView.java`
- Modify: `client/ImplantLayer.java`, `client/ChamberScreen.java`

**Interfaces (produced):**
- `static CompoundTag ImplantLayer.override`: null normally; when set, used instead of `ImplantData.worn(...)`
- `static boolean ImplantLayer.onBack(String implantId,String slotId)`: false if there is no model
- `ChamberModelView.focus(BodySlot slotOrNull,boolean turned)`: sets the target and eases from the current position; repeating the same target does not restart the move
- `ChamberModelView.render(GuiGraphics g,int x1,int y1,int x2,int y2,float baseScale,float mouseX,float mouseY,LivingEntity player,CompoundTag worn)`

- [ ] **Step 1: Draw the model.** Replace the `renderEntityInInventoryFollowsMouse` call with `InventoryScreen.renderEntityInInventory(GuiGraphics,float x,float y,float scale,Vector3f,Quaternionf,Quaternionf,LivingEntity)`, clipped with `enableScissor` to the dark panel. With `s=baseScale*zoom`, `cx,cy` the panel center, and `turn` in degrees:

```java
float eyeX=cx-side*Mth.cos(turn*Mth.DEG_TO_RAD)*s, eyeY=cy-(1.62f-height)*s;
boolean away=Math.abs(turn)>90;
float fx=away?0:(float)Math.atan((eyeX-mouseX)/40), fy=away?0:(float)Math.atan((eyeY-mouseY)/40);
// yBodyRot=180+turn+fx*20; yRot=yHeadRot=yHeadRotO=180+turn+fx*40; xRot=-fy*20
// camera=rotationX(fy*20 degrees); pose=rotationZ(PI).mul(camera)
// draw at (eyeX,cy), scale s/getScale(), translate (0,height*getScale(),0)
```

  Mouse coordinates here are absolute screen positions. Save the five rotation fields, `ImplantLayer.override` and the four armor items first; set armor to `ItemStack.EMPTY` for the draw; restore everything and disable the scissor in `finally`. This replaces the current `mx,my+modelScale*.3f` line.
- [ ] **Step 2: Camera control.** Slot buttons call `focus`. Keep the existing 650 ms opening zoom by passing it through `baseScale`.
- [ ] **Step 3: Preview.** Extract `private int hoveredRow(int mx,int my)`, covering the whole row, and use it for the preview and the tooltip. The tooltip keeps its current area, which excludes the button. Build `worn` from `menu.loadout()`, then put the hovered implant into the selected slot. During an install use the operating implant and slot instead and ignore hovering. Focus the selected part and turn when `onBack` is true; when hovering ends, return to the view the player had chosen.
- [ ] **Step 4: Run `./gradlew :neoforge:build`.** Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Check in game** at GUI scales 2 and 4, with both a wide-arm and a slim-arm skin:
  - every slot centers the correct side of the body, and nothing draws outside the panel
  - the face follows the mouse at full-body and head zoom
  - Cybernetic Spine and Nano Processor turn the character around
  - with full armor on, the preview is visible, and the armor is still worn after closing
  - a second player outside sees no preview
- [ ] **Step 6: Commit** `Add chamber camera focus and implant preview`.

### Task 4: Surgery visuals and docs

**Files:** Modify `client/ChamberScreen.java`, `README.md`, `docs/VERIFICATION.md`

- [ ] **Step 1: Scan line and sparks.** While `menu.surgery` is active, draw a 1 px `0xff64e8d3` line with a 6 px `0x3364e8d3` trail that sweeps the model panel top to bottom every 20 ticks. For 4 ticks after each pulse, draw 8 random 1-2 px `0xffffe9a8` sparks within 14 px of the panel center. Smooth elapsed time with the frame's partial tick.
- [ ] **Step 2: Status.** Replace the `BODY / n OF 10` label with `INSTALLING <NAME> <percent>%` or `REMOVING <NAME> <percent>%`, and draw a 2 px progress bar along the bottom of the panel. Show `PREVIEW` at the panel's top right while previewing. Disable every button except Finish & exit during surgery, and restore the correct states afterwards.
- [ ] **Step 3: Build and check in game.** Expected: the line, sparks and sounds agree; progress never runs backwards; buttons recover after both a finished and a refused surgery; another player hears the sounds and sees the sparks.
- [ ] **Step 4: Update docs.** Describe surgery time, cancelling, camera and preview in the README. In `VERIFICATION.md`, record only the checks actually run, and note that the external Marionette suite must now wait 40 ticks after an install and 20 after a removal, and will see 13 synced values instead of 10.
- [ ] **Step 5: Commit** `Show surgery progress in the chamber`.

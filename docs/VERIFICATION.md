# NeoForge 1.21.1 runtime verification

Verified on 2026-09-14 against **Minecraft 1.21.1, NeoForge 21.1.248, Java 21.0.11 (Temurin)**.

Tested file: `skylore-implants-neoforge-0.2.0+1.21.1.jar`

SHA-256: `b95b8c0e6ca40767d5c5fe8c5f6a8411ce03c85bc3fc49743f86f1e7a62b3bf0`

The jar loaded by the client is byte-identical to the one `./gradlew clean build` produced. It was
installed in the `mods` directory of an ordinary NeoForge 1.21.1 client, alongside Marionette 0.5.1.
No development source classes were loaded.

## How it was driven

The client exposed Marionette's HTTP API on `127.0.0.1:25602`. Worlds, the rig, the player, the
chamber menu and every assertion were driven over that socket; the game window was never focused and
no input was synthesized.

## Runtime results

### Registry sweep — `POST /test/sweep {"namespace":"augment"}`

| Category | Total | Failed |
| --- | --- | --- |
| blocks | 1 | **0** |
| items | 41 | **0** |
| models | 42 | **0** |
| lang keys | 42 | **0** |
| effects | 0 | **0** |

The sweep places every block and reads it back, gives one of every item, applies every effect, checks
every block and item model against the missing model, and checks every translation key. It is the
reason "all forty items exist and render" does not need forty hand-written assertions.

### Assertion suite — `augment-implants`

**15 of 15 tests passed, 0 failed.** Two worlds were used, one per run of the suite, both created by
the suite itself and named `augment-verify`.

| Test | What it establishes |
| --- | --- |
| the chamber's two halves place and read back | both block states, `half`, `facing` and `closed` |
| the chamber drops itself when it is broken | the 1.21 `loot_table` path and the `half=lower` condition |
| an implant recipe actually crafts | `IRI/CXC/IRI` in a real crafting table yields `augment:cyber_arm` |
| walking into the chamber closes the door and opens the menu | occupancy, both halves going `closed=true`, the menu opening with 10 synced properties |
| an implant installs into the slot it fits | the server accepts button `9` then `69`; torso reads catalog index 38; the item leaves the inventory |
| the installed implant puts its effect on the player | `minecraft:water_breathing` appears in `/state` |
| removing the implant gives the item back | torso returns to 0 and the item is in the inventory again |
| an implant that does not fit the selected slot is refused | Cyber Arm into Head is rejected, the item is kept |
| the placeholder implant cannot be installed at all | Cortex Connector is rejected |
| an implant with no matching item in the inventory is refused | the server also checks ownership, not just slot compatibility |
| the augmented nervous system shortens a negative effect | 100 s of Slowness lands as 1395 ticks instead of 2000 — the duration mixin is live |
| the cyber brain boosts the experience an orb gives | a 100-point orb grants ≥120 — the orb mixin is live |
| catalog implants and the chamber item are registered and obtainable | `give` succeeds and `inventory_contains` matches for a spread of IDs |
| the chamber closes again for a player who comes back | the transient lock is re-acquired after a release |
| the chamber opens again when the player walks out | the door releases when the occupant leaves |

Reports: `marionette/reports/augment-implants-final.json`, plus every intermediate run. The sweep
result is `marionette/reports/`-adjacent; the raw sweep answer was kept as JSON alongside the run.

### Persistence across a save

Driven as a separate sequence rather than a suite, because a suite cannot leave and re-enter its world:

1. create a void world, place the chamber, walk in;
2. install `synthetic_lungs` — torso property reads `38`, `/state` shows Water Breathing;
3. `POST /world/leave`, which saves;
4. `POST /world/open` the same save, walk back in.

Torso still reads `38` and Water Breathing is re-applied. This exercises the rewritten
`SavedData.Factory` / `HolderLookup.Provider` / `ItemStack.CODEC` path, which is the part of the port
with the largest API change and no compile-time safety net.

### Logs

The client log for the verified run contains **no `[ERROR]` lines at all** and no `augment`-related
warnings. `RecipeManager` reports `Loaded 1330 recipes`, so all 40 mod recipes parse. An earlier run
did log `Parsing error loading recipe augment:*` for all 40; that was a genuine 1.21 schema break
(`"result": {"item": ...}` had to become `"result": {"id": ...}`) and is fixed in the tested jar.

## Screenshots

- `screenshots/augment-chamber-gui.png` — the Modification Chamber screen with the player model, the
  body-slot picker and a filtered install list.
- `screenshots/augment-chamber-open.png` — the chamber in the world with its door leaves telescoped
  back into the frame, which is the custom block entity renderer running on the rebuilt vertex API.
- `screenshots/sweep-augment.png` — the sweep's top-down grid.

## Scope

This covers the behaviour listed above on NeoForge 21.1.248 with no other gameplay mods installed.
Not covered: a dedicated server, other NeoForge 21.1.x builds, other modpacks, multiplayer,
non-creative play, and the effects that need a mob or a fight to observe (shield disabling, Warden
targeting, ore bonus drops, fall damage, bow draw speed). Those code paths compile and are wired to
the same events as the tested ones, but they were not exercised here.

# 0.3.0: power, set bonuses and chamber surgery

Checked on 2026-12-22 against **Minecraft 1.21.1, NeoForge 21.1.248**, using a development client
(`:neoforge:runClient`) joined to a development dedicated server (`:neoforge:runServer`) on a virtual
display. The packaged jar was then loaded from the `mods` folder of a server and a client with none of the
project's own classes, still through the development launcher.

## Build and unit tests

`gradlew :neoforge:build` succeeds and produces `skylore-implants-neoforge-0.3.0+1.21.1.jar`.
`ImplantLoadoutTest`: 17 tests, 0 failures. `SurgeryTest`: 5 tests, 0 failures.

## Packaged jar and mismatched versions

| Check | Observed |
| --- | --- |
| packaged 0.3.0 jar on server and client | no errors from the mod; joined, previewed and installed a Cybernetic Spine (`2 / 12`, item used) |
| original 0.2.0 jar (built from `159da9c`) joining that server | refused at login, naming Skylore Implants; never entered the world |

NeoForge's refusal text names the two network versions the wrong way round. The numbers in it are network
versions (1 for 0.2.0, 2 for 0.3.0), not mod versions.

## A world saved by 0.2.0

In a build of 0.2.0 (commit `9ccfc66`), eight implants were installed through the chamber: Nano
Processor, Nano Skin, two Hyper Legs, two Bio Optic Eyes, Nano Weave Muscle and Plasma Pulse Arm
(17 power). The server was stopped, and that world was opened with the new code.

| Check | Observed |
| --- | --- |
| meter and footer | red `17 / 12`, "Over power limit" warning, 8 of 10 slots filled |
| single effects still work | Hyper Legs (movement speed 0.12), Nano Skin (armor 2), Nano Weave Muscle (knockback resistance 0.25), Night Vision from Bio Optic Eye |
| pair and set bonuses paused | Hyper Legs pair (speed not 0.13), Nanotech set (armor not 4), Bio Optic Eye pair (Blindness could be applied) |
| server refuses an install while over the limit | with the client's own check temporarily removed, clicking Install left the Cybernetic Hand in the inventory and the slot empty |
| removal | both eyes and one arm implant returned to the inventory |
| bonuses return once it fits | at `11 / 12`: speed 0.13, armor 4 |
| server log | no client-class errors |

In a second copy of the same save, the Nano Skin entry was renamed to an implant ID that does not exist.
The server started, the chamber opened, the slot read Empty and counted 0 power (`15 / 12`), and another
implant could be removed. The unknown entry stayed in the saved data.

An installed Mech Jaw was given a component that does not exist. The slot still showed it as installed, the
meter counted it, and removing it returned a plain Mech Jaw.

## Power limit and bonuses

Run while the features were written, on the same kind of setup.

- At a full meter the next Install button is disabled. With the client's own check temporarily removed,
  the button could be clicked and the server refused the install.
  A Power Core raises the supply to 18; removing it shows red over the limit and returns the core.
- Item and chamber tooltips show power, pair and set lines. The meter and warning fit at GUI scale 4.
- Pairs seen working: Bio Optic Eye, Digital Retina, Holo Display Arm, Hydraulic Limbs, Hyper Legs,
  Hyper Vision Lens, Mech Tendons, Nano Weave Muscle, Optic Enhancer, Plasma Pulse Arm, and Pulse Wrist
  (crossbow).
- Sets seen working: Nanotech armor, Pulse Network attack speed, and Cyber Frame mining speed (by
  timed block breaking, ordering only).
- Removing a Power Core paused the leg and eye pair bonuses; putting it back restored them.

## Chamber surgery: server

Run on the same kind of setup while the features were written.

| Check | Observed |
| --- | --- |
| install and removal | the item moved only when the surgery finished; a second click used no second item |
| Escape, `/kill` (keepInventory) or disconnect during an install | item kept, slot empty |
| Escape during a removal | implant stayed installed |
| `/clear` during an install, or the chamber broken | nothing installed |
| removal with a full survival inventory | the implant dropped with its custom name |
| enchanted implant | enchantment intact after install, server restart and removal |
| sounds | with temporary logging in the server, each sound was played at the expected moments: start, finish and cancel once each, the pulse 4 times per install and 2 per removal |

In creative with a full inventory a removed implant is dropped, and vanilla then discards it when the
player picks it up.

## Chamber surgery: screen

| Check | Observed |
| --- | --- |
| camera | all 10 slots centre their part; clicking the slot again returns to the full body; the turn to a back implant is continuous (checked with the move temporarily slowed) |
| preview | shows on the matching side, over an installed implant too; seen on the back for Nano Processor and Cybernetic Spine |
| armour, sword, shield, cape | hidden in the view; inventory unchanged afterwards (the cape was a temporary test texture) |
| progress | name, rising percentage and bar for install and removal; scan line; sparks after the pulses; no backwards step in the captured frames |
| buttons | only Finish & exit usable during surgery, page arrow included; normal again after a finish, after a refusal (`/clear` mid-install) and after a window resize mid-surgery |
| GUI scale 4 | a long name moves to its own line and is shortened; `PREVIEW` moves below the implant count |
| slim skin | arms fit and centre |

## Two players

A second client watched from outside the chamber.

- The hover preview did not appear on the player in the world; the implant did once installed.
- The start, grindstone and finish sounds showed as subtitles (there is no audio device).
- Sparks from the front (20 fps captures): white cross-shaped sparks at the body part, through the glass and
  just beside the chamber, one to a few at a time and gone within about a quarter of a second. All four pulses
  of a torso install and both of a removal were visible; in a head install three were clear and one barely showed.
- Servo Motor Arm against a raised shield: the shield's cooldown lasted 4.9 s with one arm and 7.9 s
  with a pair, measured from screen recordings.

## Automated testing

The external Marionette suite has not been run against this build. It must now wait 40 ticks after an
install and 20 after a removal, and will see 14 synced values on the chamber menu instead of 10: the
10 slots, then the surgery's operation, slot, elapsed ticks and implant index.

## Not verified

- A normal (non-development) client or server installation, and any modpack.
- Sounds by ear, and the cancel sound as heard by a second player.
- A second player's view of sparks from any angle but the front, and a removal's sounds at a second player.
- Extra or forged button presses from a modified client, apart from a double-click and forced installs at full
  power and over the limit.
- Restoring armour and implants when drawing the chamber view throws (code reading only).
- Six of the eight back implants by eye (only Nano Processor and Cybernetic Spine were looked at).
- A real account cape, and an elytra.
- Surgery across a dimension change.
- Bow draw speed with the Pulse Wrist (only a crossbow was tried).
- Exact mining multipliers, and Cybernetic Hand on its own.
- The over-limit pause for the client-side zoom and target display.
- The over-limit pause for the Pulse Network and Cyber Frame sets (only Nanotech was seen paused).
- On the old save: Plasma Pulse, mining drops and other non-attribute effects.
- That the state after removals survives a restart.
- A placeholder implant's tooltip.

# 0.4.0: robot arm surgery

Checked on 2026-12-22 against **Minecraft 1.21.1, NeoForge 21.1.248**, with the same kind of setup as
0.3.0: development clients joined to a development dedicated server on virtual displays, then the
packaged jar.

## Build and unit tests

`gradlew :neoforge:clean :neoforge:build` succeeds and produces `skylore-implants-neoforge-0.4.0+1.21.1.jar`.
64 tests, 0 failures: `ImplantLoadoutTest` 17, `SurgeryTest` 7, `ArmRigTest` 19, `SurgerySceneTest` 9,
`WatchedSurgeryTest` 9, `ChamberSyncTest` 3.

## Packaged jar and mismatched versions

SHA-256 of the jar: `6f099828c6d5fbf66f59f17ed10fef454632142020d9727e6e44a0ec28da9d76`. It was loaded from the
`mods` folder of a server and a client with none of the project's own classes, still through the
development launcher.

| Check | Observed |
| --- | --- |
| logs of the server and the client | no errors from the mod |
| install (Cyber Arm, right arm, a sword in that hand) | ran to the end on the chamber screen; one item used, buttons usable again |

These rows ran on an earlier build of 0.4.0 (SHA-256 `ee1c58556807d48836fd9d2b6902f8de55d7ff1a366e6db6e4733ba740bb9a09`),
before the changes under "Held items and sneaking" below, and were not repeated:

| Check | Observed |
| --- | --- |
| logs of the server and both clients | no errors from the mod |
| removal (Cybernetic Spine) | ran to the end; slot empty, item returned, buttons usable again |
| install (Power Core) | arms carried it in, pressed it on and welded it with sparks; flash, arms folded; one item used |
| second client outside, during that install | arms, implant and sparks seen through the closed front glass |
| original 0.3.0 jar (built from `0cbed3e`) joining that server | refused at login, naming Skylore Implants; never entered the world |

As before, NeoForge's refusal text names the two network versions (2 for 0.3.0, 3 for 0.4.0) the wrong way round.

## Arms on the chamber screen

Frame recordings, mostly at GUI scale 2 with the wide skin.

| Check | Observed |
| --- | --- |
| install and removal | Power Core, Cybernetic Spine, Cyber Arm on each arm, Hyper Legs on the left leg |
| Bio Optic Eye | install on each eye, removal from the left eye |
| GUI scale 4, slim skin | Cyber Arm install on each arm and removal from the right, Power Core install; a Bio Optic Eye install, checked by one screenshot |
| GUI scale 4, Cybernetic Spine | install and removal |
| `/clear` mid-install | no flash, the claw took the implant away; buttons usable again |
| Escape mid-install | item kept |
| Hide Lightning Flashes on | no flash |
| player scale 0.5 | arms and implant line up |
| shaking, progress bar | the patient shook only after bursts, judged on the frames the scan line did not cross; the bar never went backwards (client at 30 fps) |

Most of these were recorded before the last changes to the arms' paths and tools, and were not all repeated.
All of them ran before the changes under "Held items and sneaking".

## Arms in the world, watched by a second player

| Check | Observed |
| --- | --- |
| Power Core from the front; Cybernetic Spine through a side window | install and removal visible, sparks at every burst, flash, arms park |
| chamber facing each of the four directions | patient faces the door, arms on the right sides |
| second player logs in, or teleports from 1500 blocks away, about halfway through | arms within 2 to 3 ticks of the patient's screen |
| Escape, `/kill` or `/kick` early, midway and late in an install | arms fold, no implant left behind |
| the item after Escape or `/kick` | still owned |
| `/clear` mid-install | no flash, the claw takes the implant away |
| patient teleported 20 blocks away | arms fold empty, nothing beside the patient |
| chamber broken mid-surgery | everything gone at once, no dropped implant |
| server stopped mid-surgery and started again | chamber opens, arms parked, slot empty, item still owned, no surgery in the block's data |
| player scale 0.5 and 1.5, full diamond armor | line up, no crash; at 1.5 the head and shoulders stick out of the chamber; a chestplate covers a torso implant |
| scale 0.5 patient kicked mid-weld | arms fold from the small body without a jump |
| Cyber Arm on each arm, Cybernetic Hand on the right hand, from the front | no elbow in front of the glass |
| patient enters looking 150 degrees away from the door | faces the door within about 0.4 s of the screen opening |
| single player | install finishes; after Escape the patient sees their own arms fold |

Apart from the teleport, the rows down to the diamond armor (and the single player row) were not repeated after
the last changes: the front elbows' depth, how the patient is turned to the door, and how the patient's size is remembered.
Several also ran before a dead patient's implant and a broken or unloaded chamber stopped being drawn.
All of them ran before the changes in the next section.

## Held items and sneaking

Whoever is in a closed chamber is now drawn standing straight with hanging arms, whatever they hold and even if
they sneak. The claw also stays .2 pixels further from the side windows, and a cancelled surgery no longer starts
a spark burst. Checked afterwards with development clients, a second player watching.

| Check | Observed |
| --- | --- |
| Cybernetic Hand on the right hand with an item in it, through the side window | arm hangs straight, item still shown; the torch's glow touches the implant's front at every burst, where the item does not cover it |
| Cyber Arm on the left arm with an item in the offhand, through the side window | the same; the claw does not flicker at the glass |
| `Sneak: Toggle` on and sneaking when entering, then a Power Core install | stands straight as soon as the door starts to close, arms line up, in the world and on the screen; the server still counts them as sneaking |
| leaving the chamber | crouches again |
| second player sneaking with a sword, beside the chamber (empty, someone waiting in it, during a removal) and against its door (during an install) | crouched, sword arm raised, body not turned, each time as beside the empty chamber |
| player scale 1.1, Power Core install | arms line up; the top of the head shows above the roof |
| Escape at about tick 10, 11 and 12 of a removal, at `/tick rate 4` | no sparks for the first two; in the third the burst at 12 had begun before the end, and faded out during the fold |

## Cancelled removal and sounds

Run on the earlier packaged build named above, with a second client watching from the front. The server was slowed
to `/tick rate 4` for each surgery, so that a key press and a sound could be placed to about a tick.

| Removal of a Power Core, 36 ticks | Observed |
| --- | --- |
| Escape at about tick 11 (twice), 21 and 31 | arms fold, no flash, Power Core still installed, no item given |
| the implant during those folds | at 11 and 21 it had not left the body; at 31 it was partly pulled off (drawn smaller) and grew back over the 10 fold ticks |
| `/kill` at about tick 21, immediate respawn | the body is gone at once, so there is nothing to settle onto; arms fold empty, no flash; Power Core still installed, no item given |

Sounds were read from the second client's subtitles, with no audio device. Ticks are from the time since the
click, to within about one.

| Surgery | Subtitles, at tick |
| --- | --- |
| install | Piston moves (start) 0; Trapdoor closes (seat) 34; Grindstone used 36, 42, 48, 54; Beacon power selected (finish) 60 |
| removal | Piston moves (start) 0; Grindstone used 12, 18, 24; Beacon power selected (finish) 36 |
| cancelled removals | Piston moves again at the cancel, and no grindstone after it |

Start and cancel share the subtitle "Piston moves", and repeated grindstones stay one line; each was told
apart by the line appearing or turning bright again.

## Seen and left as is

- A held item, implants on the arms and hands, and the idle arm sway poke through the chamber walls.
- One bar of the Cyber Arm shares a plane with its shoulder plate and flickers there, wherever it is worn. The model
  has not changed since it was added.
- The doors play their closing animation for anyone who first sees a closed chamber.
- At player scale 1.1 the ceiling makes the patient crouch. They are drawn standing, so that the arms line up, and
  the top of the head shows above the roof.
- On enlarged players an elbow can flip over in one frame, in finished as well as cancelled surgeries, first at about
  scale 1.35. The entrance only fits players up to about 1.25, so it takes a teleport or a size change inside.
  Found in a temporary unit sweep of scales 0.2 to 2, repeated on this code; not seen in game.
- With slim arms the claw can be about half a pixel off.

## Automated testing

The external Marionette suite has not been run against this build. The chamber menu still has 14 synced values,
but the suite must now wait 70 ticks after an install and 46 after a removal before the buttons work again.

## Not verified

- A normal (non-development) client or server installation, and any modpack.
- Sounds by ear, including the new one when an implant seats, and their volume and pitch.
- The exact tick of each sound, and the cancel sound of an install.
- A refused removal in the game: nothing ordinary changes the slot during a removal. Only how the arms put the
  implant back is unit tested (`ArmRigTest.cancelledRemovalPutsItBack`), not the server's refusal.
- Frame rates above 30.
- An implant without a model in the game (unit test only).
- A watcher changing dimension mid-surgery.
- Two chambers at work at once (from the code, one chamber's glass hides the arms of another behind it).
- High latency, and a real lost connection (`/kick` was used).
- That nobody is turned while the chamber is open (code reading only).
- A server below 20 ticks per second: clients count at their own rate, so other players see the arms finish before
  the surgery does (code reading only).
- A sneaking patient with a cape, an elytra or a parrot on the shoulder. From the code, those stay where sneaking
  puts them; the cape is not drawn on the chamber screen.
- Slim arms while holding something or sneaking, a shield in use, left-handed players, and other mods that pose
  players or show the body in first person.
- Walking in while holding something or sneaking: for those checks the patient was teleported onto the spot.
- Hyper Legs on the right leg, and Hide Lightning Flashes as a second player.
- The power, bonus and 0.2.0-world checks of 0.3.0 were not repeated.
- The rest of the 0.3.0 "Not verified" list above is still open, except that a second player has now seen
  sparks from the side as well as the front, and has had a removal's and a cancel's sounds as subtitles.

# 0.4.1: held items hidden in the chamber

Checked on 2026-12-22 against **Minecraft 1.21.1, NeoForge 21.1.248**, with the same kind of setup as 0.4.0. What
someone holds is no longer drawn while they are shut in the chamber, from the moment the door starts to close until
it is fully open again. They are drawn standing straight for that long too; in 0.4.0 that ended when the door
started to open. This replaces what 0.4.0 says above about held items. The network version is still 3.

`gradlew :neoforge:clean :neoforge:build` succeeds, 64 tests, 0 failures. None of them covers the hiding.
SHA-256 of the jar: `4e5d8f6a8f44c3e415f004463eb1666fdbaee09d2d002504a9794f979a4d69cf`. A rebuild gets another one,
because the build writes its time into the jar.

| Check | Observed |
| --- | --- |
| netherite sword and shield, second player watching from the front (development clients) | shown outside; gone as the door closes, while waiting and during a Power Core removal; back once the door is fully open; both items still in the hands |
| armor stand with a sword beside the chamber | sword drawn throughout |
| packaged jar on server and client, iron sword in hand, own view from the front | the same after an install of a Cyber Arm; no errors from the mod |

Not verified: the open items of 0.4.0, an item in use while entering, and other mods that draw held items themselves.

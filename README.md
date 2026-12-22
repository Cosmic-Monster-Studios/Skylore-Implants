# Skylore Implants

A Minecraft **1.21.1 NeoForge** mod with 39 functional cybernetic implants, a documented Cortex Connector placeholder, and a two-block-tall walk-in modification chamber.

## Install

Use Java 21, Minecraft 1.21.1, and NeoForge 21.1.248 or later in the 21.1.x series. Put the Skylore Implants jar in the `mods` directory on both the client and server; the server and every player need the same version of the mod. There is no other required dependency; the mod uses NeoForge's own registry and event APIs.

The 1.20.1 Forge build this replaces lived on Architectury API. That dependency is gone: NeoForge 21.1 supplies everything the shared layer needed, so nothing else has to be installed alongside the jar. See [docs/PORTING.md](docs/PORTING.md) for what moved and where.

## Use

1. Craft a Modification Chamber, or find it and the implant items in the **Skylore Implants** creative tab.
2. Place it on a floor with two free blocks above the floor. The doorway faces you.
3. Carry an implant and walk into the chamber. The six door leaves close over 1.4 seconds, then the augmentation screen opens.
4. Select **head, torso, right/left eye, right/left hand, right/left arm, or right/left leg**. Choosing a slot moves the view to that part, and choosing it again returns to the full body. Hover an implant to read its effect and preview it on your body. The list shows all compatible implants and how many you carry.
5. Install is a short surgery that takes 3 seconds and consumes one item when it finishes; Remove takes 1.8 seconds. Each body slot holds one implant, and each implant draws power from a limited supply (see below). Remove returns that item with its data components intact; a full inventory drops the returned item at your position.
6. Choose **Finish & exit**, or press Escape, to reopen the chamber. Walk out through the front.

**Surgery.** Two robot arms carry the implant in, press it onto your body and weld it; to remove one, they cut it loose and pull it off. The chamber screen shows this with a scan line and a progress bar, and players nearby hear it and see the arms at work through the glass. Items in your hands are hidden while you are shut in, so that they do not poke through it. The arms then fold away for half a second, after which the other chamber buttons work again. A new implant flashes white, unless the **Hide Lightning Flashes** accessibility option is on. Closing the screen, dying or leaving the chamber cancels it: nothing is consumed and nothing changes. Everything is checked again at the end, so if the item is gone by then, nothing is installed.

**Preview and camera.** Hovering a list row shows that implant in the selected slot with a `PREVIEW` label, even if you do not own it or cannot power it. Only you see it, and only in the chamber screen. The character turns around to show implants that sit on your back. Armour, held items and capes are hidden in this view so they do not cover implants.

The left panel displays your actual player model with a short zoom-in transition. Hyper Vision Lens uses **Z** to zoom while playing; rebind it in Controls. Installed implants survive death, dimension travel, and restarts.

**Power.** You have 12 power; a Power Core raises it to 18 and a Techno Core to 15. The meter at the top of the chamber screen shows draw and supply, and an install that would not fit is refused. Implants already installed never switch off: if you are over the limit (for example after updating a world from 0.2.0) you keep every effect and can remove implants, but cannot install anything that draws power until you fit.

**Bonuses.** The same implant on both sides of one body part can earn a pair bonus, and three themed sets (Nanotech, Cyber Frame, Pulse Network) earn a set bonus. Both pause while you are over the limit. Item tooltips show each implant's power, pair and set; the [catalog](docs/IMPLANTS.md) lists them all.

Every installed implant shows on your body, and other players see it too. Each one sits on the body part it is installed in and moves with it. Implants fit under worn armour, so a helmet, chestplate, leggings or boots hide them. Lights on the implants glow in the dark.

Cortex Connector is intentionally blank: it has a clearly labelled placeholder tooltip and the vanilla structure-void placeholder icon, with no effect, recipe, or installable body slot.

See [the complete implant and recipe catalog](docs/IMPLANTS.md). Each implant recipe uses four iron ingots, two copper ingots, two redstone, and its unique core ingredient. These recipes are initial balance choices because the cards do not prescribe recipes.

## Build

With Java 21 selected:

```powershell
./gradlew.bat build
```

The installable jar is `neoforge/build/libs/skylore-implants-neoforge-0.4.1+1.21.1.jar`. The `-sources.jar` is for development. Gradle resolves Minecraft and NeoForge through the ModDevGradle plugin from the official NeoForged Maven repository.

## Run the development client

With Java 21 selected, run this from the project directory:

```powershell
./gradlew.bat :neoforge:runClient
```

This starts the NeoForge development client with Skylore Implants. Marionette is not included in this project, its dependencies, or its distributable jar. Automated testing tools are maintained separately.

## Project layout

- `common/`: registries; implant catalog, persistence and behavior; chamber block, menu, renderer and screen; vanilla mixins; textures and recipes.
- `neoforge/`: NeoForge entrypoint, networking and events, extended attribute bindings, client event registration and build configuration.
- `art/implants/`: body-model source. `implant_art.py` holds every implant's cubes, paints the textures, checks each one fits under armour, and exports the models the game draws. `models/` holds the matching Blockbench files.
- `docs/PORTING.md`: the loader boundary and what a Fabric port would still need.
- `docs/VERIFICATION.md`: the runtime evidence for this build.

The common sources are compiled straight into the NeoForge jar using official Mojang mappings. They contain no loader imports at all; the only loader surface is the two `Platform` function fields that `neoforge/` fills in.

The display name is **Skylore Implants**. The internal mod ID and registry namespace remain `augment` to preserve chambers, inventories, and installed implants in worlds created with the initial build. Commands continue to use IDs such as `augment:modification_chamber`; the original Trello item names, including Augment Brain Chip and Augment Shield, are unchanged.

## Assets and provenance

The [Trello Implants column](https://trello.com/b/FPK4H0oH) supplied the 39 item names, effect descriptions, supported slots, and original 32×32 textures. The forty-card snapshot is in `common/src/main/resources/assets/augment/implants.json` with links to each source card.

The chamber is derived from the supplied Mystical Index `art/blockbench/modification_chamber` assets. The runtime geometry retains all 214 cubes, face UVs, the three original textures, and six telescoping door groups. Its original 2.5-block height is adapted to two blocks, preserving a 12-unit-wide entrance and 29.5-unit-high interior. GUI panels and the player zoom are rendered in code. Asset ownership remains with their respective authors; no third-party assets are relicensed here.

The editable original is included in `art/modification_chamber`. After editing it, run `python tools/export_chamber.py` to regenerate the runtime quads and inventory model. The exporter performs the two-block height adaptation.

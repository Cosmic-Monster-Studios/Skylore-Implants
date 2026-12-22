# Implant catalog

Source: https://trello.com/b/FPK4H0oH, Implants column, retrieved 2026-09-09. The Power and Pair columns are this mod's own balance values, not from the Trello cards.

40 registered items; Cortex Connector is intentionally a non-installable placeholder with the vanilla structure-void icon. Its effect and slot await specification. All other item textures are the original 32×32 Trello attachments.

Each body slot accepts one implant. A card effect stacks only when the card says “per arm” or “per hand”; other duplicated implants activate that effect once. A matching left and right pair of some implants upgrades the effect (see Pair bonuses). Installed implants survive death and travel, and are saved per UUID in the overworld data file. Removing an implant returns its original item NBT.

Recipes use four iron, two copper, two redstone and the listed core; these are initial balancing choices.

## Power

Every implant draws power. The base supply is **12**. Power Core adds **6** and Techno Core adds **3**; both are torso implants, so only one can be worn. An install is allowed when the total draw afterwards is no more than the supply afterwards, and an implant that draws 0 is always allowed.

**Over the limit.** Installed implants never switch off. A player who is over the limit, after updating from 0.2.0 or removing a Power Core or Techno Core, keeps every implant's effect and can remove implants freely, but cannot install anything that draws power until the total fits. Pair and set bonuses are paused while over the limit; this is the only penalty.

## Pair bonuses

A pair is the same implant in the right and left slot of one body part. The pair bonuses are listed in the Pair column of the table below; a pair upgrades the single effect, and numbers in that column are totals, not additions to it. One arm plus one leg is not a pair. Two pairs of the same implant (both arms and both legs) give the bonus once. Cyber Arm and Cybernetic Hand already stack per limb and get no pair bonus.

## Sets

| Set | Needs | Bonus |
|---|---|---|
| Nanotech | Nano Processor, Nano Weave Muscle, and Nano Skin or Nano Bloodstream | +2 armor |
| Cyber Frame | Cyber Brain, Cyber Arm, Cybernetic Hand | +10% mining speed |
| Pulse Network | Impulse Booster or Pulse Enhancer, Plasma Pulse Arm, Pulse Wrist | +10% attack speed |

## Implants

| Implant | Slots | Effect | Power | Pair | Recipe core | Source |
|---|---|---|---|---|---|---|
| Augment Brain Chip | head | Increases cognitive functions.  XP orbs and smelting give +10% experience. | 1 | | lapis_lazuli | [Card](https://trello.com/c/CDra6wxv) |
| Augment Shield | torso | Filters toxins from the blood.  Immune to Poison. Wither damage reduced by 25%. | 2 | | milk_bucket | [Card](https://trello.com/c/wRFkcIrQ) |
| Augmented Nervous System | torso | Enhances neural connections.  Slowness, Weakness, Mining Fatigue, and Blindness last 30% less time. | 1 | | string | [Card](https://trello.com/c/uwvt7o5Q) |
| Bio Feedback System | torso | Monitors and optimizes bodily functions.  If hunger is 6 or lower, restore 1 hunger every 15 seconds. | 1 | | bread | [Card](https://trello.com/c/QbsCEykC) |
| Bio Optic Eye | l_eye, r_eye | Enhances visual acuity.  Permanent Night Vision. | 2 | Immune to Blindness and Darkness. | golden_carrot | [Card](https://trello.com/c/MlGmGgTm) |
| Bio Skeleton | torso | Reinforces the entire skeletal structure.  20% knockback resistance. Fall damage -15%. | 2 | | bone_block | [Card](https://trello.com/c/dwjAWukr) |
| Cyber Arm | r_arm, l_arm | Engineered for strength and precision.  +1 melee damage per arm. | 2 | | iron_axe | [Card](https://trello.com/c/O37Pei5F) |
| Cyber Brain | head | Enhances brain functions.  XP orbs, smelting, and breeding give +25% experience. | 2 | | experience_bottle | [Card](https://trello.com/c/SuQrBayY) |
| Cybernetic Hand | l_hand, r_hand | Grants enhanced dexterity and strength.  +15% mining and digging speed per hand. | 2 | | iron_pickaxe | [Card](https://trello.com/c/w2Yv4qDc) |
| Cybernetic Spine | torso | Provides superior structural support.  +4 safe-fall distance. No elytra kinetic crash damage. | 2 | | slime_block | [Card](https://trello.com/c/LtL7OaR5) |
| Data Hub | head | Centralizes all cybernetic data processing  Pull dropped items and XP orbs from 2 extra blocks away. | 2 | | hopper | [Card](https://trello.com/c/RRI8NHK4) |
| Digital Retina | l_eye, r_eye | Improves vision clarity.  Hostile mobs within 16 blocks get Glowing. | 2 | Range increases to 24 blocks. | glowstone_dust | [Card](https://trello.com/c/HPzIXoCZ) |
| Energy Converter | torso | Converts calories more efficiently.  Food restores +2 hunger (1 extra drumstick). | 1 | | baked_potato | [Card](https://trello.com/c/4RPhUdKr) |
| Giga ear | head | Amplifies distant sound.  When a hostile starts targeting you, it gets Glowing for 5 seconds. | 1 | | note_block | [Card](https://trello.com/c/ETdB0shy) |
| Holo Display Arm | l_arm, r_arm | Projects holographic displays.  Looking at a mob shows its name and health in the action bar. | 1 | Also shows the target's armor. | glass_pane | [Card](https://trello.com/c/YTZ84W01) |
| Hydraulic Limbs | l_arm, r_arm, l_leg, r_leg | Hydraulic actuators in every limb.  +0.5 block/entity reach. Auto-step 1-block heights. | 2 | Reach bonus increases to 0.75 blocks. | piston | [Card](https://trello.com/c/l1dvmDTf) |
| Hyper Legs | l_leg, r_leg | Grants superhuman speed.  +20% movement speed. Speed I, not II. | 2 | Movement speed bonus increases to 30%. | sugar | [Card](https://trello.com/c/Usud7dnG) |
| Hyper Vision Lens | l_eye, r_eye | Grants telescopic vision.  Keybind zooms FOV, like using a spyglass. | 1 | Stronger zoom. | spyglass | [Card](https://trello.com/c/XLMUbUyN) |
| Impulse Booster | torso | Increases reaction time.  +15% attack speed. | 2 | | repeater | [Card](https://trello.com/c/8ASCDLXA) |
| Mech Jaw | head | Increases bite force and vocal abilities.  Unarmed mining is stone-tier. Unarmed hits deal +1 damage. | 1 | | stone_pickaxe | [Card](https://trello.com/c/TnSGSFte) |
| Mech Tendons | l_arm, r_arm, l_leg, r_leg | Reinforced artificial tendons.  +10% mining speed. +15% swim speed. | 1 | Bonuses increase to 15% mining and 25% swim speed. | kelp | [Card](https://trello.com/c/aXEd9YlZ) |
| Mind Link | head | Connects to external networks.  Item and XP orbs within 12 blocks get Glowing. | 1 | | ender_eye | [Card](https://trello.com/c/bHMStfNB) |
| Nano Bloodstream | torso | Enhances bodily functions at the cellular level.  Regeneration I while at 3 hearts or below. | 3 | | ghast_tear | [Card](https://trello.com/c/22YSiCpR) |
| Cortex Connector |  | Placeholder. Effect and body slot are not specified yet. Cannot be installed. | 0 | | None | [Card](https://trello.com/c/Ch4PXFjM) |
| Nano Processor | head | Accelerates local computation.  Ores you mine have a 10% chance to drop one extra item. | 3 | | diamond | [Card](https://trello.com/c/Dl0ZlNgr) |
| Nano Skin | torso | Provides superior protection.  +2 armor points. | 2 | | iron_chestplate | [Card](https://trello.com/c/CtHIcvvL) |
| Nano Weave Muscle | l_arm, r_arm, l_leg, r_leg | Nanoweave muscle fiber.  25% knockback resistance. | 2 | Knockback resistance increases to 35%. | rabbit_hide | [Card](https://trello.com/c/AsoDjATU) |
| Neural Interface | head | Allows direct control of cybernetic systems.  +1 block reach. | 2 | | comparator | [Card](https://trello.com/c/BYr4EvIX) |
| Optic Enhancer | l_eye, r_eye | Enhances visual perception with augmented reality overlays  While sneaking, chests, barrels, and spawners within 12 blocks emit particles. | 2 | Also reveals ender chests and shulker boxes. | ender_pearl | [Card](https://trello.com/c/YCvfaony) |
| Plasma Pulse Arm | l_arm, r_arm | Discharges a plasma pulse on impact.  Melee hits set the target on fire for 2 seconds. | 2 | Burn lasts 4 seconds. | blaze_powder | [Card](https://trello.com/c/cb6YMQcV) |
| Power Core | torso | Boosts energy reserves.  Sprinting, swimming, and jumping drain 25% less hunger. | 0 (supply +6) | | coal_block | [Card](https://trello.com/c/eWZ0bbp9) |
| Pulse Enhancer | torso | Boosts bio-electric pulse efficiency.  Any heal you receive is 20% stronger (potions, gapples, regen, lifesteal). | 2 | | glistering_melon_slice | [Card](https://trello.com/c/J7mIAJBk) |
| Pulse Wrist | l_hand, r_hand | Enhances pulse accuracy.  Bows and crossbows draw 15% faster. | 1 | Bows and crossbows draw 25% faster. | bow | [Card](https://trello.com/c/LlydZM9V) |
| Quantum Interface | head | Connects to quantum networks.  Falling more than 3 blocks grants Slow Falling for 3 seconds. 8 second cooldown. | 2 | | phantom_membrane | [Card](https://trello.com/c/DPfuNx4h) |
| Sensory Module | head | Enhances sensory perception.  While sneaking, you make no vibrations. Sculk sensors and wardens ignore you. | 2 | | white_wool | [Card](https://trello.com/c/Hl0BvdkF) |
| Servo Motor Arm | l_arm, r_arm | High-torque servo motors.  Melee hits disable enemy shields, like an axe. | 2 | Shields stay disabled for 8 seconds. | sticky_piston | [Card](https://trello.com/c/PhUcqSm2) |
| Synthetic Heart | torso | Ensures enhanced endurance and vitality.  +2 max health (1 extra heart). | 2 | | golden_apple | [Card](https://trello.com/c/LocPBNHp) |
| Synthetic Lungs | torso | Enhances respiratory efficiency.  Water Breathing. +30% swim speed. | 2 | | pufferfish | [Card](https://trello.com/c/tR9C6LVw) |
| Virtual Assistant Node | head | Provides a virtual assistant.  HUD overlay: coordinates, facing, and time of day. | 1 | | compass | [Card](https://trello.com/c/sNUnBIub) |
| Techno Core | torso | Stabilizes implant power draw.  +1 armor toughness. Helps against strong hits. | 0 (supply +3) | | obsidian | [Card](https://trello.com/c/hxzGpMaN) |

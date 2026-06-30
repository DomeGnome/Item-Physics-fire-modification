# ItemPhysics Fire

A small NeoForge add-on that **re-creates the classic ItemPhysic feature**: if you throw a torch
onto a flammable surface, the surface catches fire.

The original [ItemPhysic](https://www.curseforge.com/minecraft/mc-mods/itemphysic) used to do this
and the behaviour was removed in a newer version — this mod brings it back as a separate add-on.

- **Minecraft:** 1.21.1
- **Loader:** NeoForge `21.1.234`
- **Java:** 21

ItemPhysic is an *optional* companion (it makes items lie flat against surfaces, which is what
makes "a torch touching a block" intuitive). This mod works without it too.

## How it works

It's built around two lists, both configurable:

| List | Default | Meaning |
| --- | --- | --- |
| **Flaming items** | `minecraft:torch`, `minecraft:soul_torch` | item entities that can start a fire |
| **Burnable blocks** | *(empty list)* + every vanilla-flammable block | blocks that can be set alight |

Every server tick, each dropped item entity is checked: if it's a flaming item and a burnable block
is within `ignitionReach` of its hitbox, a dwell timer counts up. Once the timer passes the
threshold, fire is placed against the burnable block and (optionally) one of the flaming items is
consumed.

Two refinements on top of the original behaviour:

- **Proximity, not just contact.** Range is measured from the item's actual hitbox, so a torch only
  needs to come *near* the wood — within a quarter of a block by default — not rest exactly on it.
- **Hardness-scaled delay.** Harder blocks take longer to catch, so logs smoulder noticeably longer
  than hay before they light. Can be turned off for a flat delay.
- **Lights the block, not the ground.** Fire is placed on the burnable block itself — its top face
  first (so a torch resting on a block lights what it sits on), then the side nearest the torch —
  rather than on the ground beside it.

The dwell timer lives on the item entity itself, so it survives chunk reloads and cleans itself up
when the item despawns.

## Configuration

`config/itemphysicsfire-common.toml`:

| Option | Default | Description |
| --- | --- | --- |
| `contactTicks` | `20` | base ticks near a burnable block before ignition (20 = 1s) |
| `scaleByHardness` | `true` | harder blocks take longer to catch (logs > planks > hay) |
| `ticksPerHardness` | `20` | extra ticks added per point of block hardness when scaling is on |
| `ignitionReach` | `0.25` | blocks past the item's hitbox a burnable block can be and still catch |
| `consumeFlamingItem` | `true` | shrink the flaming item's stack by one when it starts a fire |
| `useVanillaFlammability` | `true` | also burn any block the game already flags as flammable |
| `flamingItems` | `["minecraft:torch", "minecraft:soul_torch"]` | items that start fires |
| `burnableBlocks` | `[]` | extra blocks to make burnable (on top of vanilla flammable ones) |

> **Effective delay** = `contactTicks + round(hardness × ticksPerHardness)` when `scaleByHardness` is
> on, otherwise just `contactTicks`. With the defaults, hay (hardness ≈ 0.5) lights in ~1.5 s and
> logs/planks (≈ 2.0) in ~3 s.

## Building

Requires **JDK 21**.

```bash
./gradlew build
```

The built jar lands in `neoforge/build/libs/` (use the file without a `-dev` / `-sources`
classifier).

## Architecture

The project uses the Architectury multiplatform layout (`common` + `neoforge`):

```
common/   loader-agnostic core (the two lists + config data)
  ItemPhysicsFire     mod id / name / logger
  BurnRegistry        the two lists + isFlaming / isExplicitlyBurnable
  FireSpreadConfig    plain holder for tunables

neoforge/ platform glue + the fire logic (uses NeoForge-only API)
  ItemPhysicsFireNeoForge  @Mod entry point; EntityTickEvent.Post -> FireSpreadHandler
  FireSpreadHandler        per-item-entity tick logic (reach scan -> dwell timer -> ignite side)
  Config                   ModConfigSpec -> pushes values into the common holders
```

## License

GPL-3.0-or-later.

# Silkworms & Moths

A gentle, vanilla-friendly life-cycle and companion mod for **Minecraft Fabric 1.21.11**.

```
Silkworm  →  Cocoon  →  Silk Moth
```

Raise tiny silkworms into elegant silk moths, then tame one, saddle up and fly.

- **Silkworm** – a tiny passive grazer with 8 natural colour morphs. Eats grass
  *vegetation* (never grass blocks), or hand-feed it grass or ferns. When full it
  seeks a leafy ceiling and pupates, hanging from the underside.
- **Cocoon** – a hanging pupa that inherits the worm's colour with a subtle
  tint, incubates on a timer, then hatches a moth.
- **Silk Moth** – an elegant cream-and-tan flyer with layered eye-spot wings.
  Wild moths live out a natural lifespan; tamed ones are forever.

## Features (v2.0.0)

- **Full lifecycle** with persistent timers, colour-variant inheritance
  (worm → cocoon) and hanging pupation under leaves and ceilings.
- Silkworms spawn naturally only in **lush caves**. Look for groups of 2–5
  on moss or near cave plants. They never spawn in water.
- **Breeding**. Stand over dry ground with two nearby, fully healed tamed
  moths. Give each one a cherry leaf. Different owners are fine. The pair
  produces one baby silkworm in a randomly selected natural colour.
  Silkworms cannot breed.
- **Growth**. Grass and ferns help a baby grow. Its cocoon counter starts
  at zero when it becomes an adult. By default it needs three meals as
  an adult, from grazing or hand-feeding, before it looks for a ceiling.
  Existing settings carry over. Check **Plants to pupate** in Mod Menu
  if you want to restore the default of three.
- **Silkworm Bucket**. Carry up to five adult worms. The icon shows the count,
  and worms come out in order with their colours intact. A blocked exit
  leaves the bucket unchanged.
- **Animated silkworms** crawl in waves, tilt their heads, blink and chew
  after feeding. All eight colours use the same animated model.
- **Animated silk moths** use the Astra model from hatching through ridden
  flight. Look for blinks, glides and a slow wing stretch after a nap.
- **Tamed moths** grow to twice their wild size, have eight hearts and never die
  of old age. They rest more during daylight and catch up with you in flight.
  An unmounted moth defends you, helps against targets you attack and retreats
  at 20% health. It avoids creepers, ghasts, teammates, worms and cocoons.
- **Riding** requires a vanilla saddle. Only the owner can equip it, remove
  it or ride the moth. The saddle stays visible when you dismount.
- **Mod Menu settings** include lifecycle timers, natural spawning, ambient
  call intervals, sound volume and silk trail density. Set either percentage
  to zero to mute the calls or hide trails. The phase-out switches are in
  `config/silkworms.json`.
- **Honest safe-removal tooling**: `/silkworms removal_check` and
  `/silkworms prepare_removal confirm` convert tamed moths to named vanilla
  Allays and clean up everything else before you uninstall.

## Environment

| | |
|---|---|
| Minecraft | 1.21.11 |
| Loader | Fabric 0.19.3 recommended |
| Fabric API | Required for 1.21.11. Versions 0.141.3 and 0.141.6 require Loader 0.17.3 or newer. |
| Mod Menu | optional |
| Java | 21 |
| Server/client | required on **both** in multiplayer |

## Building

```sh
sh gradlew build
```

On Windows, run `.\gradlew.bat build` in PowerShell. Use JDK 21.
Install `build/libs/silkworms-2.0.0.jar`. The JAR with the `-sources`
suffix is for developers.

## Getting started in-game

1. Back up your world, close the game and replace any older Silkworms JAR
   in `.minecraft/mods`. Keep one copy alongside Fabric API. The removal
   commands below are only for uninstalling. Skip them during an upgrade.
2. **Survival**: explore a lush cave — silkworms live on the moss. Scoop some
   up with a bucket. Feed adult worms short grass, tall grass, ferns or
   large ferns to advance pupation.
3. **Creative**: the Spawn Eggs tab has Silkworm, Cocoon and Silk Moth eggs
   for testing each stage; the Tools tab has the Silkworm Bucket.
4. Feed a moth **three cherry leaves** to tame it. It grows but stays bare.
   Your free-flying moths usually stay about five blocks away. Hold cherry
   leaves in either hand to call them within reach, even at full health.
   Put the leaves away and they spread out again.
   Feeding a hurt moth heals it first. Give another leaf once it is fully
   healed to start breeding. Dismount before breeding. The parents need
   five minutes to recover after a successful pairing.
5. Right-click your moth with a **vanilla saddle**. This uses one saddle in
   Survival and leaves it in your hand in Creative. Remove any lead, then
   right-click again to mount. You can keep the saddle in hand in Creative.
6. Hold **W** to fly, look to steer and press **Space** to climb. Release
   **W** to hover during manual flight. Look about **8° down** to fly level.
7. Once airborne, press **Ctrl + W** or double-tap **W** to start cruise.
   Release the keys and keep steering with the mouse. The moth gradually
   reaches 1.6× its normal forward speed. Tap **S** to brake. Landing,
   hitting a wall or dismounting also ends cruise. Land before dismounting.
   These defaults follow your Minecraft movement keys and sprint timing.

**Managing the saddle** — Shift + right-click your moth with an empty hand
on foot, or press the inventory key (default **E**) while riding. The single
slot accepts a vanilla saddle. Removing it dismounts you, so land first.
You can also use shears on the unmounted moth to drop the saddle.

**Upgrading an existing world** — Moths with a saved v0.10.0 saddle keep
it. If your pet had no recorded saddle, equip one before riding again.

## Balance

All tuning values live in one place:
[`SilkwormsBalance.java`](src/main/java/com/fluffybacon/silkworms/SilkwormsBalance.java)
(plants required, timers, spawn weights, flight speeds, follow/teleport
distances, …). Player-facing timings are also in the Mod Menu config.

## Compatibility

Silkworms uses Fabric's screen API for the saddle slot and adds no mixins,
access wideners, custom blocks or world data. Install matching versions of
Silkworms and Fabric API on **both server and client**. Mod Menu is
optional. See [COMPATIBILITY_AND_REMOVAL.md](COMPATIBILITY_AND_REMOVAL.md)
for the full compatibility notes and registry stability rules.

## Removing the mod

Silkworms adds persistent entities, items, and item data. Removing the jar
without cleanup may leave missing content or lost entities/items (including
tamed pet moths). The recommended removal path is to run the cleanup command
**while the mod is still installed**:

1. Back up the world.
2. Move any mod items from placed containers into your inventory.
3. Run `/silkworms removal_check` (dry run), then
   `/silkworms prepare_removal confirm` (op level 2+).
4. Pick up any saddles dropped where moths converted to Allays. Repeat the
   commands and collect saddles in any remaining important areas.
5. Save, stop, remove the jar, reopen.

Tamed moths are converted to vanilla Allays (same spot, same name — a
friendly stand-in, not the same pet). Full details, limitations and honesty
notes: [COMPATIBILITY_AND_REMOVAL.md](COMPATIBILITY_AND_REMOVAL.md).

## Testing

Run `/function silkworms:demo` to preview moth animations and
`/function silkworms:clear_comparison` to remove the display specimens.
Use `/silkworms testsound` to hear the six mob calls. See the
[release checklist](docs/RELEASE_TEST_CHECKLIST.md) and [changelog](CHANGELOG.md).

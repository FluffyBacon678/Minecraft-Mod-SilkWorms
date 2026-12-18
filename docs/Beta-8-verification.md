# Silkworms & Moths 2.0.0-beta.8

**Build under review** is the Java 21 Gradle build for Fabric on Minecraft
1.21.11. The installable file is `silkworms-2.0.0-beta.8.jar`.

SHA-256 `2BD9B09F99A935FAB769820A498F2DD9E028037C648CAEF4B44D7DE1DB1FEDDD`

## What changed for existing players

The v2 branch began with an older source snapshot than the published
0.10.0+lush.1 JAR. This build brings back the missing gameplay and sound
features while keeping the v2 models, riding controls and owner spacing.
The v2 code uses the existing vanilla saddle and item IDs.

- Cherry leaves attract and breed adult worms. Grass and ferns develop them.
  Oak leaves no longer advance growth as they did in the previous beta.
- A baby grows gradually with feeding. The colour-only bucket accepts adults,
  so releasing a baby cannot turn it into an adult instantly.
- A companion can rest farther from the owner in daylight. Showing cherry
  leaves still brings it close. At low health it retreats from pursuers.
- Early v2 pets previously capped at 12 health can now reach 16.
  Loading a pet does not heal it.

## Verification results

The Gradle build ran all nine build tasks successfully. The project does
not have a Gradle unit test suite. Separate test harnesses exercised the
remapped JAR in disposable client and server worlds.

| Area | Result |
| --- | --- |
| Upgrade | Loaded actual bare and saddled 0.10.0+lush.1 pets. Owners, names, scale, health and saddle state survived. A custom 32-point health base also survived. |
| Lifecycle | Checked natural spawn conditions, all eight colours, parent inheritance, grazing rules, support loss and hatching. The saved 1,199-tick search expired after one more tick. |
| Pathfinding | A sealed target caused 60 path requests in 1,212 ticks and one ground cocoon at tick 1,200. The reachable target produced a hanging cocoon. |
| Buckets | Five count states, old count-only buckets, blocked releases and order of variants passed. |
| Movement | Actual Survival client confirmed Ctrl+W, double-tap W, manual hover, pitch offset, braking, collision, landing and resetting on remount. |
| Animation | Checked 1,920 worm poses, 12,800 rider poses and timing across 30, 60 and 120 FPS. Repeated bites and repeated inventory draws did not reset the pose. |
| Wings | Captured 66 views with Horseman and the rendering mods. Sampled night and underside views showed no recurrence of the earlier striping. |
| Mod pack | An isolated client with copies of the installed mods passed the eight-colour, crawl, rest and feeding checks. After allowing for Axiom's first-run pause, client and server both recorded exactly one grass consumed and one cherry leaf used for healing. |
| Companion | With four pets, steady-state mean horizontal distance was 4.94 blocks empty-handed, 1.46 with cherry leaves in either hand, and 4.68 after putting them away. Daytime rests can increase the distance after walking. |
| Saddle | Tested Survival and Creative, ownership, named equipment, shift-click removal, drops and eight dismount cases including low ceilings. |
| Config and audio | Mod Menu opened at 320 by 240 logical pixels. All 12 controls fit. Tested both gain channels and mute, six caller-only diagnostic events and preservation of extra config fields. The three original audio files decode successfully. |
| Removal | Ran cleanup twice in an isolated world. Saved and reopened it in a separate server process with Fabric API and without Silkworms. Both named Allays and the chunk marker remained. |

## Performance sample

Each case used 7,200 measured world ticks after warm-up. These are total
wall times for a small, flat server test world with one simulated player.
They do not predict client FPS or the tick rate of a large save.

| Scenario | Mean milliseconds per tick |
| --- | ---: |
| Empty platform | 0.0120 |
| Eight worms | 0.0969 |
| Eight tamed moths | 0.0746 |
| Eight moths called with cherry leaves | 0.0977 |

## Before publishing stable

Check the restored sounds at normal game volume with `/silkworms testsound`,
then listen to a group of pets in ordinary play. Run a longer session with
the intended shader and resource packs and check two real clients for
simultaneous feeding, owner-only inventory and dismounts. Server-side
simulated players and packet checks cover the logic but cannot judge mix
quality, shader output or multiplayer latency.

The build logs include deprecation warnings. Review the affected client
and bucket calls before a later Minecraft or Gradle upgrade.

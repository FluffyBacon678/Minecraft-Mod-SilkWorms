# Silkworms & Moths 2.0.0-beta.9

The Java 21 Gradle build for Fabric on Minecraft 1.21.11 passed. The
source snapshot matches the project and the remapped JAR has the expected
version, resources and classes. Runtime tests used disposable worlds.

**File** `silkworms-2.0.0-beta.9.jar`

**SHA-256** `06CB1445B6F1B5389F08FCA3A8DED6FF2BA627BA085ADBD5052DF039848B1281`

## Server results

| Test | Result |
| --- | --- |
| Moth pairing | Both the same-owner pair and the different-owner pair produced one baby silkworm each. Different owners were simulated on the server. |
| Feeding | Three tame feeds remained separate from healing and courtship. A pet healed from 11 to 15 to 16 before it could accept a breeding feed. Extra leaves during courtship and cooldown were preserved. |
| Interruption | Mounting or injuring a parent during courtship prevented birth. A successful pair retained the cooldown across a reload. |
| Airborne parents | Parents over seven blocks above the platform produced a baby on the platform at full health. With water below both parents, no baby spawned. With one dry spot, exactly one baby spawned there. |
| Worm breeding | Worms rejected breeding food. Forcing legacy love data could not produce another worm. |
| Growth | Three juvenile grass feeds reduced the remaining growth time and earned zero cocoon progress. After 17,368 more ticks the worm was an adult. Two adult feeds were insufficient. The third led to one matching cocoon. |
| Grazing | Only successful plant removal counted. All eight colours transferred to cocoons. A reachable support produced a hanging cocoon and an inaccessible support triggered the ground fallback at tick 1,200. |
| Companion spacing | Four pets averaged 5.24 blocks away empty-handed, 1.46 with cherry leaves in either hand, and 4.94 after the leaves were put away. |
| Compatibility | Existing pet ownership and saddles, owner-only riding, inventory transfers, bucket order, hatching and sound packets passed. |

## Cleanup and restart

Running cleanup twice produced two named vanilla Allays and returned the
saddle once. With both Allays in the same chunk, a second server running
Fabric API alone loaded both names and the world marker.

The separate-chunk test also passed. The save contained Hazel in chunk
(0, 0) and Acorn in (0, 1), both tagged as converted Allays. The initial
test queried the entity list before the second chunk had loaded.
After explicitly loading the area with `ServerWorld.loadChunks`, the
server found both named Allays alive on the original save without the mod.

## Existing settings

The default **Plants to pupate** value is three. Upgrading keeps an existing
custom value. Use Mod Menu to change it in singleplayer or set
`grassPlantsRequired` in the server configuration for multiplayer.

## Survival client

An isolated client using copies of 124 installed mod JARs plus Fabric API,
Beta 9 and the test harness loaded all eight worm colours. A grass feed
triggered a bite, the worm crawled and the moth rested. A healing feed
restored four health and triggered the flutter. With two full-health pets,
the client and server both recorded two cherry leaves consumed. Hearts
appeared and a single healthy baby silkworm was visible on the ground.

## Performance and remaining checks

Each scenario used 7,200 measured ticks after warm-up in a small flat
server world with one simulated player. These are total world tick times.

| Scenario | Mean ms per tick | 95th percentile ms per tick |
| --- | ---: | ---: |
| Empty platform | 0.0122 | 0.0162 |
| Eight worms | 0.0741 | 0.1158 |
| Eight tamed moths | 0.0752 | 0.1068 |
| Eight moths called with cherry leaves | 0.0835 | 0.2093 |

Before stable, check simultaneous feeding and saddle access from two
real clients, listen to the sound mix and run a longer flight with the
intended shader and resource packs. The server timing sample cannot
predict client FPS in a large base.

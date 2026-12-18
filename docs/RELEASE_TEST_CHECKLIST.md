# Silkworms & Moths - Release Test Checklist (v2.0.0)

Automated gates (run per release):
- [ ] `./gradlew build` — BUILD SUCCESSFUL
- [ ] Client smoke: dev client reaches title screen, mod init logged, no
      missing textures / model-layer errors
- [ ] Dedicated server: `runServer` reaches `Done (…)!`, no client-class leak
- [ ] Cleanup commands compile/register

## Lifecycle

- [ ] Adult worms cannot enter love mode or breed. Load two Beta 8 worms
      previously in love and check that they no longer mate.
- [ ] Grass advances baby age without advancing pupation. Babies cannot be
      bucketed or pupate. Once grown, two meals must leave a worm short of
      pupation. The third starts the search with default settings.
- [ ] Repeated feeding keeps the chewing motion continuous. Check moving
      and pre-cocoon silk trails at 0%, 100% and 200% density.
- [ ] Save a blocked full worm at 1,199 search ticks, reload and verify a
      single ground cocoon on the following tick.
- [ ] Check all eight colours in daylight. Worms should blink independently,
      keep the body joined when crawling and chew after accepted bites.
- [ ] Disable mobGriefing mid-nibble and check the plant survives. With
      growth disabled, check worms leave vegetation untouched.
- [ ] Give a full worm a valid but unreachable ceiling. After 1,200 ticks
      check for exactly one ground cocoon of the same colour.
- [ ] Silkworm spawn egg works; worm grazes vegetation only (ground never
      converts to dirt); `mobGriefing false` stops grazing
- [ ] Hand-feed three grass plants or ferns and check for a hanging cocoon
- [ ] Full-health, full-grown worm does NOT consume food
- [ ] Cocoon hangs under leaves/ceilings; support broken → drops, keeps growing
- [ ] Cocoon inherits the worm's tint and hatches into an unnamed, unsaddled wild moth
- [ ] Wild moth flies gently, stays near ground, dies of old age
- [ ] Save/reload mid-cycle: timers resume, no duplicate moths

## Variants & bucket
- [ ] Mixed worm colours spawn; colours persist across save/reload
- [ ] Bucket holds 5, tooltip counts, variants remembered in order
- [ ] Legacy count-only buckets (pre-0.4.1) still work
- [ ] Cleanup converts buckets → vanilla bucket + string per worm

## Moth appearance

- [ ] Toggle Photon while in a world with a flapping moth. Watch for
      full-screen flashes from above, below, on foot and while riding.
      Repeat with the second camera preview and upscaling independently
      disabled. Record the game resolution and active shader settings.
- [ ] With Horseman installed, check that looking down while riding
      fades the mount in first person and leaves third person opaque.
- [ ] Watch a long rest. Both wings open gently after the nap, then fold
      again. Movement, food and riding should interrupt the stretch.
- [ ] Hatched, egg-spawned and `/summon silkworms:silk_moth ~ ~1 ~` moths
      use the animated Astra model. Check blinking, antennae and wing motion.
- [ ] Watch several flaps at close range from above, below and at a shallow
      angle, including at night. Both wing surfaces and antennae should remain
      textured without flickering stripes. Repeat with Sodium and Iris.
- [ ] Repeat the overhead view at night with Horseman 1.7.2 installed.
      Group several saddled and bare moths together. Check for stripes
      and speckles on the wing spots during both halves of the flap.
- [ ] Ordinary names and legacy `{Style:1}`, `{Style:2}`, `{Style:999}` still show Astra
- [ ] Optional comparison with `/function silkworms:compare` shows Original
      on the left and Astra on the right. Clear with `/function silkworms:clear_comparison`.

## Taming & companion

- [ ] Three cherry leaves tame the moth. It grows to 2× size and remains bare.
- [ ] A hurt pet heals first. Feeding two fully healed, unridden pets one
      cherry leaf each produces exactly one baby silkworm on dry ground.
      Repeat for pets with different owners and for hovering parents.
- [ ] Extra leaves during love or cooldown are not consumed. Check cooldown
      after reload and confirm that breeding never grants saddle access.
- [ ] With several healthy pets in open space, stand still empty-handed.
      Moths should spread roughly 4–6 blocks away. Walk, stop and check again.
- [ ] Show cherry leaves in each hand separately. Pets come within reach.
      Switch to oak leaves or empty hands and check they drift back out.
      Another player's leaves should not call them. Check that a leashed
      moth stays tethered and a ridden moth remains under rider control.
- [ ] Follows owner; elytra catch-up; air-teleport only when far behind
- [ ] Other tamed moths keep up while owner rides one
- [ ] Defends owner against pursuing hostiles and assists against owner
      targets. Ignores teammates, creepers, ghasts, worms and cocoons.
- [ ] Check retreat at 20% health and a healing flutter visible to a second
      client. Check daytime rest and the full stretch in the demo.
- [ ] Tamed moth never dies of old age

## Saddles and riding
- [ ] Dismount in open air and under a low roof. Repeat after removing the
      saddle. Opening the saddle inventory must not restart a resting pose.
- [ ] Wild moths reject saddles. Tamed moths cannot be ridden bare.
- [ ] Owner right-clicks with a vanilla saddle. Survival consumes one,
      Creative keeps it. A second saddle cannot be added.
- [ ] Another player cannot equip, remove or access the saddle or mount the moth.
- [ ] Shift + right-click on foot opens one slot. Try normal clicks and
      shift-clicks, reject other items and check that the preview updates.
- [ ] A named saddle and owner persist across save/reload. Check v0.10.0
      `HasSaddle` true, false and missing. Only true restores a missing saddle.
- [ ] Owner can mount a saddled moth with an empty hand or a held block.
      Leashed moths refuse riders, and ridden moths refuse leads.
- [ ] Look-steer (slight look-down stays level; steep dives), jump climbs,
      idle hovers, sneak dismounts safely (never inside blocks)
- [ ] In midair, hold W once and release to hover. Two slow taps also stop.
      Repeat with Ctrl + W and then a quick double-tap of W. Each sprint
      gesture should keep flying after all keys are released. Check with
      remapped keys and the configured double-tap interval.
- [ ] Cruise accelerates gradually to 1.6× manual forward speed. Aim 8°
      down for level flight, at the horizon to climb and lower to descend.
      Tap S to cancel. Test a landing and a wall collision separately.
      Take off or remount without input and verify cruise stays off.
- [ ] AI pauses while ridden and resumes on dismount. In F5, check rider
      alignment and smooth wing motion at hover, slow flight and full speed.
- [ ] Saddle stays visible after dismount. Opening inventory (E) while mounted
      shows the slot. Removing the saddle dismounts the owner and hides the saddle.
- [ ] Shears on an unmounted moth drop one saddle. A saddled moth drops one on death.

## Natural spawning
- [ ] No new natural worms in forests, even on moss or next to azaleas
- [ ] At a lush cave boundary, each natural spawn is inside the lush caves biome
- [ ] Lush caves: packs ~2–5 on moss/near azalea/cave vines; none in water
- [ ] `naturalSilkwormSpawning=false` (+ restart) stops natural cave spawns
- [ ] Previously saved forest worms survive reload. Eggs, buckets and
      `/summon` still work outside lush caves.

## Config
- [ ] Check the new icon, all nine sliders, two toggles and Done at the
      minimum GUI size. Verify an old config keeps its extra keys.
- [ ] Listen to all six calls with `/silkworms testsound`. Check subtitles,
      volume, sound channel, zero volume and another player's silence.
- [ ] Mod Menu gear opens screen; sliders persist to `config/silkworms.json`
- [ ] Phase-out toggles work (growth, hatching, taming, riding)

## Safe removal (on a COPY)

- [ ] Convert two differently named pets in neighbouring chunks. After
      restart without Silkworms, load both chunks and find both named Allays.
- [ ] `removal_check` counts correctly with loaded-chunk warnings
- [ ] `prepare_removal confirm`: tamed → named tagged Allays; wild/worms/
      cocoons removed; buckets/eggs converted/removed; summary correct
- [ ] Successful conversion drops exactly one equipped saddle. Bare moths
      drop none. Failed conversion leaves the moth and its saddle intact.
- [ ] Remove jar → world reopens clean, Allays intact

## Modpack
- [ ] Launch a copy of the installed pack in an isolated game directory.
      Check models and controls, then look for repeated mod errors in the log.

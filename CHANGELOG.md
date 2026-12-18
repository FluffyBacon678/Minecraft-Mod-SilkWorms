# Silkworms Changelog

## v2.0.0

- New animated moths and silkworms, with distinct poses for resting,
  feeding, flight and riding. All eight worm colours carry into cocoons.
- Give one cherry leaf each to two healthy, tamed moths to produce a baby
  silkworm. The moths may belong to different players. Only adult worms
  earn cocoon progress, with three grass or fern meals by default.
- Equip a vanilla saddle to fly. Use Ctrl + W or double-tap W in the air
  to cruise, then tap S to brake. Hold cherry leaves to call your pets.
- Wild worms remain rare and spawn naturally only in lush caves.
- Existing settings and saved saddles carry over. Replace the old JAR
  directly when upgrading. This release uses the same code as Beta 10.

## v2.0.0-beta.10

- Improved compatibility with Horseman 1.7.2. Fully visible moths now use
  their cutout texture on foot and in third person. The first-person
  mount still supports fading when looking down. Both paths draw only
  the facing side of each wing.
- Tested with Photon and Horseman. See the
  [Beta 10 shader checks](docs/Beta-10-verification.md).

## v2.0.0-beta.9

- Moved breeding to fully healed, tamed silk moths. One cherry leaf per
  parent produces one baby silkworm. The parents may have different owners.
  Healing and taming each require their own feed.
- Newborns appear on dry ground below the parents and use the normal
  silkworm colour distribution. Only adult meals count toward the default
  three grass or fern meals required for a cocoon.
- Silkworms no longer breed. Existing worms keep their age, colour and
  cocoon progress, and the old mating state clears on load.

## v2.0.0-beta.8

- Restored 0.10 worm breeding with cherry leaves, babies, inherited colour,
  grass and fern feeding, pre-cocoon silk trails and five bucket icons.
- Restored wild moth attraction to cherry leaves, daytime resting, owner
  defence and assistance, low-health retreat, wing dust and 16 HP for pets.
  Retained the v2 models, saddle, sprint gestures and companion spacing.
- Restored the original sounds, subtitles, diagnostic command, volume, delay
  and trail settings. Updated the Mod Menu icon and display name.
- Smoothed repeated bites and saddle-screen animation timing. Healing cues
  come from the server. The demo now completes the stretch after a nap.
  Expanded the camera bounds to include wing tips without changing collision.
- Checked dismount clearance under low roofs. Fixed lost cocoon progress on
  reload, blocked bucket releases and duplicate cleanup of dying moths.
- Babies grow gradually when fed and stay out of colour-only buckets until
  adulthood. Natural spawning uses the dry lush-cave checks from 0.10.0+lush.1.
- Preserve unknown configuration fields and avoid overwriting unreadable files.

## v2.0.0-beta.7
- Silkworms crawl in a ripple from tail to head. They have tiny prolegs,
  blinking eyes, rosy cheeks, moving feelers and a short chewing animation
  after a successful feed or graze. All eight original colours remain.
- Resting moths stretch their wings after a nap. Their neck fluff moves
  with breathing and feeding. Tamed moths watch their owner's cherry
  leaves without searching every nearby player's hands.
- Full worms retry blocked routes once a second and form a ground cocoon
  after a minute if they cannot reach a hanging spot.
- Grazing respects disabled growth and checks mobGriefing again at the
  final bite. Only successfully removed vegetation counts toward growth.

## v2.0.0-beta.6
- Tamed moths now give their owner room to move. In open space they
  usually drift about five blocks away.
- Hold cherry leaves in either hand to call your moths into reach, even
  at full health. Put the leaves away and the moths spread out again.
  Leashed and ridden moths ignore the call.

## v2.0.0-beta.5
- Restored hands-free flight from v0.10.0. While airborne, use sprint
  with forward or double-tap forward. Cruise builds to 1.6× speed and
  follows your aim with the existing 8° upward offset.
- Press back to brake. Landing, hitting a wall and dismounting end cruise.
  Minecraft handles the sprint key and double-tap timing.

## v2.0.0-beta.4
- Fixed wing and antenna flicker with Horseman 1.7.2 and other renderers
  that draw both sides at once. The two surfaces now sit slightly apart.
  The original textures, animations and riding controls are unchanged.

## v2.0.0-beta.3
- Fixed dark stripes and flickering on flapping wings and antennae. Each
  side keeps its original texture and lighting.

## v2.0.0-beta.2
- Wild, tamed and ridden moths now use the animated Astra model by default.
  Natural silkworm spawning is unchanged.
- Taming doubles the moth's size. Only the owner can equip a vanilla saddle
  and ride the moth. The saddle stays equipped between rides and across saves.
- Shift + right-click on foot or open your inventory while riding to manage
  the saddle. Removing it dismounts the rider. Shears also work on foot.
- Tamed moths with a saved v0.10.0 saddle keep it. Older pets without a
  recorded saddle need one before they can fly with a rider.
- Successful cleanup conversion to an Allay drops the equipped saddle.

## v2.0.0-beta.1
- Silkworms now spawn naturally only in lush caves. Existing worms can
  still live anywhere, and you can still release them from buckets or
  use spawn eggs and commands in any biome.
- Cave spawn rates, group sizes and moth visuals are unchanged from v0.6.0.

## v0.6.0 — Survival Beta
- Release-prep milestone on the v0.5.8 feature baseline: refreshed README,
  Modrinth page draft, release test checklist, media shot list and GitHub
  release notes. No gameplay, art, sound, spawning or cleanup changes.
- The mod is now considered feature-complete for survival beta play:
  lifecycle, variants, bucket, taming, riding, combat assist, lush-cave
  spawning, config, and safe-removal tooling.

## v0.5.8
- Removed the legacy classic moth entirely: every moth renders the approved
  refined look; old `Style` NBT is ignored safely (any value, no crash).
  Renderer simplified to a single model; classic texture removed from the jar.

## v0.5.7
- The refined moth became the **default** adult moth (all old saved moths
  upgrade automatically; nothing in gameplay produces the classic look).
- Natural silkworm spawning in **lush caves**: packs of 2–5 near moss and
  lush vegetation, never in water. Spawn group moved to AMBIENT so
  underground spawning actually works; forest spawning preserved.

## v0.5.6
- Refined ("royal") moth beauty pass: broader swept wings (10×7 / 8×6),
  bolder layered eye-spot pattern, fuller feather antennae, and a head/neck
  fix (closed a 1-unit gap; added a subtle fluffy collar).

## v0.5.5
- Hotfix: classic moths rendered garbled when a refined moth was on screen —
  the model swap now happens per-entity at render time (vanilla cow pattern).

## v0.5.4
- Added the refined silk moth as a summon-only test style (`{Style:1}`),
  fully additive alongside the then-default classic moth.

## v0.5.3
- Ride polish: mounted flight aims 8° above the exact look pitch (no more
  accidental descent); other tamed moths keep up with a riding owner via
  faster chase, quicker re-pathing and target leading — teleport is now an
  emergency fallback only. Sprint auto-cruise investigated and deferred
  (vanilla sprint input cannot carry a hands-free cruise).

## v0.5.2 — Safety Release
- **New admin commands** (op level 2+): `/silkworms safety_audit`,
  `/silkworms removal_check` (dry run), `/silkworms prepare_removal` +
  `confirm` — cleanup-friendly removal while the mod is installed: tamed
  moths convert to named, tagged vanilla Allays; wild moths/worms/cocoons are
  removed; silkworm buckets become vanilla buckets + 1 string per stored worm.
- **Data hardening**: bucket variant lists clamp to capacity even if item data
  is edited/corrupted; legacy count-only buckets covered; all NBT reads
  already default safely (verified in audit).
- **Phase-out config toggles** (file-only, all default on):
  `enableSilkwormGrowth`, `enableCocoonHatching`, `enableMothTaming`,
  `enableMothRiding`.
- **Docs**: new `COMPATIBILITY_AND_REMOVAL.md` (registry stability rules,
  honest removal guide, Allay conversion note, loaded-chunk limitation),
  README compatibility/removal sections.
- **Metadata**: Mod Menu declared as `suggests`; dedicated-server startup
  added to the release test matrix.
- No gameplay, texture, model, riding or combat changes.

## v0.5.1
- Tamed moths grow to 2× size (vanilla SCALE attribute; model, hitbox and
  rider seat scale together).
- Wolf-style pet combat: defends the owner and assists on the owner's target;
  hostile mobs only, never creepers, never while ridden.

## v0.5.0
- Rideable tamed silk moth (owner-only, empty-hand mount, one passenger).
  Vanilla Happy Ghast-style controlled flight: look-steered, jump ascends,
  look-down descends, idle hover, sneak safe-dismount. ~2× Happy Ghast speed.

## v0.4.2
- Feeding/taming items are consumed only when they actually do something
  (growth, taming progress, or healing).

## v0.4.1
- Silkworm buckets remember each stored worm's variant; cocoons inherit the
  worm's variant with subtle tints. Legacy buckets keep working.

## v0.4.0
- Silkworm Bucket (holds up to 5 worms). Eight silkworm color variants with
  weighted natural spawning.

## v0.3.x
- Tameable silk moth companion (cherry leaves), harness visual, better-than-
  Allay following with elytra catch-up and air relocation, defensive combat,
  hanging cocoons, hand-feeding, config screen via Mod Menu.

## v0.1.0 – v0.2.x
- Core lifecycle (silkworm → cocoon → silk moth), concept-art models and
  textures, spawn eggs, natural spawning, Mod Menu config.

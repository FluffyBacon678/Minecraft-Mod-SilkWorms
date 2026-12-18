# Silkworms & Moths 2.0.0-beta.10

**Follow-up for 2.0.0** - The original reporter confirmed that the flashing
stopped. The stable JAR passed a 1,097-frame client test with Photon 1.4
and ObserverCam 2.0.1, including mounted views and camera preview toggles.
No full-screen black flashes were detected. The notes below describe the
earlier Beta 10 tests.

**SHA-256** `ED1BFEFB5E5BEC7182E633F1E2D57C2BEE2A00B6FA0751696F2466F67AC4C241`

## Scope

Horseman 1.7.2 can select a two-sided translucent layer for an opaque
moth. Both wing surfaces already have their own textures. Beta 10 checks
for that specific layer when Horseman is installed. In normal views it
restores the model's cutout layer. For the local player riding in first
person it keeps transparency and culls the back faces.

The Java 21 Gradle build passed. Comparing the contents of both JARs
showed changes only to the client moth renderer, its nested classes,
the client render state and version metadata. Server behaviour, geometry,
textures, animation timing and controls are unchanged.

## Photon 1.4 checks

The test switched on Photon inside a separate Minecraft world. It used
Iris 1.10.6, Sodium 0.8.12 and the saved Photon options. The camera viewed
a single moth, a group by day and night, the underside of a wing, and a
saddled mount in first and third person. Controls included looking away
from the moths and hiding the HUD.

| Beta 10 setup | Frames sampled | Full-screen black frames |
| --- | ---: | ---: |
| Iris and Sodium, 2560 × 720 | 2,076 | 0 |
| With Horseman, Voxy, FSR1 and ObserverCam, 1280 × 720 | 2,094 | 0 |
| Copy of 124 installed mod JARs plus Fabric API and test tools, 1280 × 720 | 769 | 0 |
| Right-side preview toggled, FSR1 on, 2560 × 720 | 1,377 | 0 |
| Right-side preview toggled, upscaling off, 2560 × 720 | 1,566 | 0 |

For comparison, Beta 9 used a two-sided translucent layer on foot
and in both riding perspectives in the same mod pack. Those 1,768
frames also showed no full-screen blackout. The change in layer
selection is verified. Its effect on the reported symptom is unknown.

The check sampled luminance across 7,882 captured game frames. Three
brightness drops were flagged, all at the scripted day-to-night switch.
Less than 0.05% of sampled pixels in those frames were near black.
The test measured Minecraft's rendered image before display. The isolated
profile used a test world, a frame cap and selected graphics settings.
It did not load the player's save, and disabled background throttling
for the full mod pack.

With Horseman installed the test confirmed cutout rendering on foot and
in third person, a culled transparent layer while riding in first person,
and working invisible and outline layer selection. Without Horseman all
normal views used cutout rendering.

The ObserverCam preview appeared as a dark rectangle in the captured
frames, including when looking away from the moths. Disabling the
preview cleared the rectangle. Disabling upscaling alone did not.
That observation was confined to the preview area. It does not explain
the report of a full-screen flash.

An early Beta 9 diagnostic client crashed inside the graphics driver
during direct pixel readback. The completed comparisons use Minecraft's
screenshot API. Neither diagnostic is included in the mod.

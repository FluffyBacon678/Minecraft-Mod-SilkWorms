package com.fluffybacon.silkworms.client.model;

import com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.util.math.MathHelper;

import static com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState.DEMO_TICKS;
import static com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState.FLUTTER_TICKS;
import static com.fluffybacon.silkworms.client.AnimationMath.ease;
import static com.fluffybacon.silkworms.client.AnimationMath.pulse;

/** Astra banks around its thorax. All top-level parts are positioned relative to that pivot. */
public final class SilkMothAstraModel extends SilkMothEntityModel {
	private static final int CYCLE = 160;
	private static final float RADIANS_PER_TICK = (float) (2 * Math.PI / CYCLE);
	private final ModelPart body;
	private final ModelPart rightRuff;
	private final ModelPart leftRuff;
	private final ModelPart head;
	private final ModelPart rightEye;
	private final ModelPart leftEye;
	private final ModelPart rightFeather;
	private final ModelPart leftFeather;
	private final ModelPart rightWing;
	private final ModelPart leftWing;
	private final ModelPart rightHind;
	private final ModelPart leftHind;
	private final ModelPart[] rightLegs = new ModelPart[3];
	private final ModelPart[] leftLegs = new ModelPart[3];

	public SilkMothAstraModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		rightRuff = root.getChild("right_ruff");
		leftRuff = root.getChild("left_ruff");
		head = root.getChild("head");
		rightEye = head.getChild("right_eye");
		leftEye = head.getChild("left_eye");
		rightFeather = head.getChild("right_antenna");
		leftFeather = head.getChild("left_antenna");
		rightWing = root.getChild("right_wing");
		leftWing = root.getChild("left_wing");
		rightHind = rightWing.getChild("hind");
		leftHind = leftWing.getChild("hind");
		for (int i = 0; i < 3; i++) {
			rightLegs[i] = root.getChild("right_leg_" + i);
			leftLegs[i] = root.getChild("left_leg_" + i);
		}
	}

	public static TexturedModelData getTexturedModelData() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();

		// Full thorax, then two tapering abdominal segments and a pale tail tuft.
		root.addChild("body", ModelPartBuilder.create()
				.uv(0, 36).cuboid(-4, -3, -4, 8, 6, 8)
				.uv(34, 36).cuboid(-3.5F, -2.5F, 4, 7, 5, 5)
				.uv(60, 36).cuboid(-2.5F, -2, 9, 5, 4, 3)
				.uv(78, 36).cuboid(-1.5F, -1, 12, 3, 2, 1),
				ModelTransform.NONE.withScale(0.5F));

		root.addChild("ruff", ModelPartBuilder.create()
				.uv(0, 53).cuboid(-5, -4, -5.5F, 10, 8, 2)
				.uv(26, 53).cuboid(-4.5F, -3.5F, -3.5F, 9, 7, 1)
				.uv(49, 53).cuboid(-3, -4.5F, -5, 6, 1, 2)
				.uv(67, 53).cuboid(-2, 3.5F, -5, 4, 1, 2),
				ModelTransform.NONE.withScale(0.5F));

		ModelPartData head = root.addChild("head", ModelPartBuilder.create()
				.uv(0, 66).cuboid(-4, -3.5F, -5, 8, 7, 5)
				.uv(28, 66).cuboid(-2, -4, -4.5F, 4, 1, 4),
				ModelTransform.origin(0, -0.1F, -2.6F).withScale(0.5F));

		addSide(root, head, "right", -1);
		addSide(root, head, "left", 1);

		// Thicken the pad upward to meet the seated rider without moving the straps or changing UVs.
		root.addChild("saddle", ModelPartBuilder.create()
				.uv(0, 82).cuboid(-3, -2.7F, -3, 6, 2, 6, new Dilation(0, 0.7F, 0))
				.uv(26, 82).cuboid(-1, -4.9F, -3, 2, 2, 1)
				.uv(34, 82).cuboid(-4.5F, -0.5F, -1, 9, 1, 2)
				.uv(58, 82).cuboid(-5, 0, -1, 1, 6, 2)
				.uv(58, 82).cuboid(4, 0, -1, 1, 6, 2)
				.uv(66, 82).cuboid(-5, 6, -1, 10, 1, 2),
				ModelTransform.origin(0, -1.5F, 0).withScale(0.5F));

		data = data.transform((ModelTransform pivot) -> pivot.moveOrigin(0, 20, -0.5F));
		return TexturedModelData.of(data, 128, 128);
	}

	private static void addSide(ModelPartData root, ModelPartData head, String side, int sign) {
		boolean mirror = sign > 0;
		// Split tips break up the outline of the ruff below the wing roots.
		root.addChild(side + "_ruff", ModelPartBuilder.create().mirrored(mirror)
				.uv(82, 54).cuboid(-1, -1, -1, 2, 4, 2)
				.uv(92, 54).cuboid(-1, 3, -0.5F, 2, 1, 1),
				ModelTransform.of(sign * 2.05F, 0.25F, -2.45F, 0.18F, 0,
						-sign * 0.40F).withScale(0.5F));
		// Half scale gives the curved corners and glint extra texels. Blink around the center.
		head.addChild(side + "_eye", ModelPartBuilder.create().mirrored(mirror)
				.uv(46, 66).cuboid(-2.5F, -3.5F, -1.5F, 5, 7, 3),
				ModelTransform.origin(sign * 2.79F, -0.25F, -4.29F).withScale(0.5F));

		// Antennae inherit the head's half scale and follow its tilt at the roots.
		ModelPartData antenna = head.addChild(side + "_antenna", ModelPartBuilder.create(),
				ModelTransform.of(sign * 2.1F, -3.1F, -2.8F, -1.19F, -sign * 0.22F, sign * 0.36F));
		antenna.addChild("plume", sheet(ModelPartBuilder.create().mirrored(mirror).uv(74, 0),
				-3.5F, 0, -11, 7, 11), ModelTransform.NONE);

		ModelPartData wing = root.addChild(side + "_wing", sheet(ModelPartBuilder.create().mirrored(mirror).uv(0, 0),
				mirror ? 0 : -22, 0, -8, 22, 15),
				ModelTransform.of(sign * 1.5F, -0.7F, 0, 0, -sign * 0.09F, 0).withScale(0.5F));
		wing.addChild("hind", sheet(ModelPartBuilder.create().mirrored(mirror).uv(0, 18),
				mirror ? 0 : -17, 0, 0, 17, 14),
				ModelTransform.of(0, 0.65F, 1, -0.04F, -sign * 0.09F, 0));

		for (int pair = 0; pair < 3; pair++) {
			root.addChild(side + "_leg_" + pair, ModelPartBuilder.create().mirrored(mirror)
					.uv(63, 66).cuboid(-0.5F, 0, -0.5F, 1, 4, 1)
					.uv(69, 66).cuboid(-0.5F, 4, -1.5F, 1, 1, 2),
					ModelTransform.of(sign * 1.45F, 1.15F, -1.45F + pair * 1.45F,
							(pair - 1) * 0.32F, 0, -sign * 0.28F).withScale(0.5F));
		}
	}

	@Override
	public void setAngles(SilkMothEntityRenderState state) {
		super.setAngles(state); // Resets all transforms and updates the harness.
		float time = state.demo ? state.age % DEMO_TICKS
				: (state.age % CYCLE + Math.floorMod(state.animationSeed, CYCLE)) % CYCLE;
		float phase = time * RADIANS_PER_TICK;
		// Even harmonics loop in both periods. Fit four complete head sways into the longer demo.
		float sway = MathHelper.sin(state.demo ? time * (float) (8 * Math.PI / DEMO_TICKS) : phase * 3);
		float happy = state.carryingRider ? 0 : pulse(state.sinceFeed, 0, 4, 12, FLUTTER_TICKS);
		animateFace(state, time, sway);
		animateFlight(state, time, phase, happy);
		if (!state.carryingRider) {
			animateReactions(state, phase, happy);
		}
	}

	private void animateFace(SilkMothEntityRenderState state, float time, float sway) {
		// Two unevenly spaced blinks. Close quickly, pause, then open more slowly.
		float blinkTime = time - (state.animationSeed >>> 8 & 15);
		float blink = pulse(time, 22.4F, 24.5F, 25.5F, 28.6F) + pulse(blinkTime, 110.5F, 113, 114, 117.6F);
		float open = 1 - 0.88F * blink;
		rightEye.yScale *= open;
		leftEye.yScale *= open;

		// Glance to one side, hold the curious tilt, and take a shorter look back later.
		float look = pulse(time, 31, 40, 53, 67) - 0.65F * pulse(time, 94, 101, 109, 122);
		float nod = pulse(time, 21, 26, 27, 34) + pulse(blinkTime, 109, 114, 115, 125);
		head.roll = 0.18F * look;
		head.yaw = MathHelper.clamp(state.relativeHeadYaw * 0.008F, -0.22F, 0.22F) - 0.11F * look;
		head.pitch = MathHelper.clamp(state.pitch * 0.006F, -0.15F, 0.15F)
				+ 0.037F * sway + 0.065F * nod - 0.05F * look;

		// Short independent flicks, just behind the head movement.
		float fan = 0.055F * sway;
		float rightFlick = pulse(time, 36, 40, 41, 49) + pulse(time, 135, 139, 140, 149);
		float leftFlick = pulse(time, 41, 45, 46, 54) + pulse(time, 96, 100, 101, 109);
		rightFeather.roll -= fan + 0.12F * rightFlick;
		leftFeather.roll += fan + 0.12F * leftFlick;
		rightFeather.pitch += 0.09F * nod + 0.13F * rightFlick;
		leftFeather.pitch += 0.09F * nod + 0.13F * leftFlick;
	}

	private void animateFlight(SilkMothEntityRenderState state, float time, float phase, float happy) {
		float rest = state.resting;
		float flight = 1 - rest;
		float speed = state.travel * flight;
		float turn = state.bank * flight;
		float climb = state.climb * flight;
		float breath = MathHelper.sin(phase * 4);
		float beat = phase * 18 + 0.32F * MathHelper.sin(phase * 2);
		// Ease in one extra wingbeat, returning to the same phase and rate as regular flight.
		if (happy > 0) beat += (float) (2 * Math.PI) * ease(state.sinceFeed / FLUTTER_TICKS);
		float stroke = MathHelper.cos(beat);
		// Deeper strokes on the way up, a shallower glide on the way down.
		float amplitude = 0.45F + 0.04F * breath + 0.10F * climb;
		// Leave room above the wing roots for the rider's legs on steep climbs and turns.
		if (state.carryingRider) amplitude *= 1 - 0.10F * Math.max(0, climb);
		float flap = amplitude * stroke - 0.15F;
		// Coast briefly only during fast, level travel. Keep flapping through turns and climbs.
		float glide = pulse(time, 66, 73, 85, 93) * ease(MathHelper.clamp((speed - 0.65F) / 0.3F, 0, 1))
				* ease(Math.max(0, 1 - 2 * Math.abs(turn) - 2 * Math.abs(climb)));
		flap = MathHelper.lerp(glide, flap, -0.11F + 0.02F * breath);
		// Sweep the wings back over the abdomen and quiet the wingbeat on landing.
		leftWing.roll = MathHelper.lerp(rest, flap, 0.17F + 0.025F * breath);
		leftWing.roll = MathHelper.lerp(happy, leftWing.roll, 0.36F * stroke - 0.14F);
		leftWing.yaw -= 0.69F * rest + 0.12F * glide;
		if (state.carryingRider) {
			leftWing.originY += 0.25F;
			rightWing.originY += 0.25F;
			leftWing.yaw -= 0.22F;
			leftWing.roll += 0.05F;
		}
		rightWing.roll = -leftWing.roll;
		rightWing.yaw = -leftWing.yaw;
		// Tuck the hindwings under their own forewings instead of crossing the tail.
		leftHind.yaw = 0.60F * rest;
		rightHind.yaw = -leftHind.yaw;
		leftHind.roll = 0.031F * MathHelper.sin(beat) * flight * (1 - glide);
		rightHind.roll = -leftHind.roll;

		// Keep the saddle fixed under a rider. Only the visual model moves.
		if (!state.carryingRider) {
			root.roll = -0.26F * turn;
			root.pitch = 0.06F * speed - 0.16F * climb;
			float hover = (0.34F - 0.22F * speed) * breath - 0.06F * MathHelper.sin(beat);
			root.originY += MathHelper.lerp(rest, hover, 0.29F);
			head.roll -= root.roll * 0.45F;
		}
		head.yaw += 0.09F * turn;
		head.pitch -= 0.055F * climb;
		rightFeather.pitch -= 0.14F * speed;
		leftFeather.pitch -= 0.14F * speed;
		if (state.carryingRider) {
			// Keep the moving plumes ahead of the rider's boots. Head parts are half scale.
			head.pitch = 0.16F + 0.20F * head.pitch;
			rightFeather.originZ -= 1.7F;
			leftFeather.originZ -= 1.7F;
			rightFeather.pitch += 0.04F;
			leftFeather.pitch += 0.04F;
		}

		float stride = rest * Math.min(1, state.limbSwingAmplitude)
				* MathHelper.cos(state.limbSwingAnimationProgress * 1.6F) * 0.45F;
		for (int i = 0; i < 3; i++) {
			float tuck = flight * (0.18F + 0.08F * MathHelper.sin(phase * 4 - i * 0.55F)) + 0.32F * speed;
			float step = i == 1 ? -stride : stride;
			rightLegs[i].pitch += tuck + step;
			leftLegs[i].pitch += tuck - step;
		}
	}

	private void animateReactions(SilkMothEntityRenderState state, float phase, float happy) {
		float fed = state.sinceFeed;
		float curious = state.interest * (1 - happy);
		float quiet = Math.min(state.stillness, state.resting) * (1 - state.interest) * (1 - happy);
		float idle = Math.max(0, state.quietTicks - (state.animationSeed >>> 12 & 15)) % 170;
		float sleepy = quiet * pulse(idle, 74, 90, 107, 118);
		// A slow wing stretch after dozing. The hindwings and collar settle last.
		float stretch = quiet * pulse(idle, 122, 136, 141, 159);
		float settle = quiet * pulse(idle, 126, 141, 145, 166);
		leftWing.roll -= 0.34F * stretch;
		rightWing.roll += 0.34F * stretch;
		leftWing.yaw += 0.29F * stretch;
		rightWing.yaw -= 0.29F * stretch;
		leftHind.yaw -= 0.14F * settle;
		rightHind.yaw += 0.14F * settle;
		head.pitch -= 0.14F * stretch;
		float fluff = 0.16F * settle + 0.12F * happy + 0.04F * quiet * MathHelper.sin(phase * 4);
		leftRuff.roll -= fluff;
		rightRuff.roll += fluff;

		// A held leaf draws just the head. Keep the body following the actual flight path.
		head.yaw = MathHelper.lerp(curious, head.yaw, state.leafYaw);
		head.pitch = MathHelper.lerp(curious, head.pitch, state.leafPitch);
		head.roll = MathHelper.lerp(curious, head.roll, 0.19F + 0.06F * MathHelper.sin(phase * 2));
		float perk = 0.16F * curious + 0.32F * sleepy;
		rightFeather.roll -= perk;
		leftFeather.roll += perk;
		float droop = 0.55F * sleepy - 0.13F * curious;
		rightFeather.pitch += droop;
		leftFeather.pitch += droop;
		head.pitch += 0.20F * sleepy;
		body.yScale *= 1 + 0.045F * sleepy * MathHelper.sin(phase * 3);

		if (happy > 0) {
			float hop = pulse(fed, 0, 5.5F, 6, 12) + 0.30F * pulse(fed, 12, 15.5F, 16, FLUTTER_TICKS);
			root.originY -= 0.93F * hop;
			head.pitch -= 0.12F * happy;
			leftFeather.roll += 0.085F * happy * MathHelper.sin(fed);
			rightFeather.roll -= 0.085F * happy * MathHelper.sin(fed);
		}

		// Brush the two feelers in turn. The preferred side and pause vary by individual.
		float first = quiet * pulse(idle, 6, 18, 28, 39);
		float second = quiet * pulse(idle, 34, 45, 55, 67);
		boolean leftFirst = (state.animationSeed & 1) == 0;
		brush(leftLegs[0], leftFeather, 1, leftFirst ? first : second, idle);
		brush(rightLegs[0], rightFeather, -1, leftFirst ? second : first, idle);
		float squint = 1 - (1 - sleepy) * (1 - happy) * (1 - 0.55F * (first + second));
		leftEye.yScale = MathHelper.lerp(squint, leftEye.yScale, 0.06F);
		rightEye.yScale = leftEye.yScale;
	}

	private void brush(ModelPart foot, ModelPart feather, int side, float amount, float idle) {
		if (amount <= 0) return;
		float stroke = MathHelper.sin(idle * 0.78F);
		head.pitch = MathHelper.lerp(amount, head.pitch, 0.30F);
		head.roll = MathHelper.lerp(amount, head.roll, side * 0.18F);
		head.yaw *= 1 - amount;
		feather.pitch = MathHelper.lerp(amount, feather.pitch, -0.66F - 0.10F * stroke);
		feather.roll = MathHelper.lerp(amount, feather.roll, side * 0.12F);
		feather.yaw -= side * 1.21F * amount;
		feather.getChild("plume").roll = side * 1.20F * amount;
		// Lower the antenna slightly before the foot reaches up to meet it.
		float reach = amount * (0.75F + 0.25F * amount);
		foot.originX += side * 0.64F * reach;
		foot.originZ -= 1.36F * reach;
		foot.originY -= 1.24F * reach;
		foot.roll += side * 0.28F * reach;
		foot.yaw -= side * 0.31F * reach;
		foot.pitch -= (1.91F + 0.15F * stroke) * reach;
	}
}

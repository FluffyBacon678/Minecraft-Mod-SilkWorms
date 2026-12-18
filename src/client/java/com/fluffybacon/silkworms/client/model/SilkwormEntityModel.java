package com.fluffybacon.silkworms.client.model;

import com.fluffybacon.silkworms.client.render.SilkwormEntityRenderState;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

import java.util.Set;

import static com.fluffybacon.silkworms.client.AnimationMath.ease;
import static com.fluffybacon.silkworms.client.AnimationMath.pulse;

/** The body ripples from tail to head with distance travelled. Idle motion uses game time. */
public class SilkwormEntityModel extends EntityModel<SilkwormEntityRenderState> {
	private final ModelPart head;
	private final ModelPart rightEye;
	private final ModelPart leftEye;
	private final ModelPart rightNub;
	private final ModelPart leftNub;
	private final ModelPart[] segments = new ModelPart[3];
	private final ModelPart tail;

	public SilkwormEntityModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		rightEye = head.getChild("right_eye");
		leftEye = head.getChild("left_eye");
		rightNub = head.getChild("right_nub");
		leftNub = head.getChild("left_nub");
		for (int i = 0; i < segments.length; i++) segments[i] = root.getChild("segment" + (i + 1));
		tail = root.getChild("tail");
	}

	public static TexturedModelData getTexturedModelData() {
		ModelData modelData = new ModelData();
		ModelPartData root = modelData.getRoot();
		// Keep the painted crown. Use plain pixels from the back for the three
		// face panels so there are no printed eyes underneath the blinking ones.
		ModelPartData head = root.addChild("head", ModelPartBuilder.create()
				.uv(0, 0).cuboid(-2, -2, -3, 4, 4, 3, Set.of(Direction.UP, Direction.DOWN, Direction.SOUTH))
				.uv(7, 0).cuboid(-2, -2, -3, 4, 4, 3, Set.of(Direction.NORTH))
				.uv(10, 0).cuboid(-2, -2, -3, 4, 4, 3, Set.of(Direction.WEST))
				.uv(3, 0).cuboid(-2, -2, -3, 4, 4, 3, Set.of(Direction.EAST)),
				ModelTransform.origin(0, 21.85F, -2.15F));
		addFaceSide(head, "right", -1);
		addFaceSide(head, "left", 1);
		// Each pair of prolegs lifts with its segment as the contraction passes.
		Dilation foot = new Dilation(-0.09F, -0.17F, -0.05F);
		for (int i = 0; i < 3; i++) {
			root.addChild("segment" + (i + 1), ModelPartBuilder.create()
					.uv(16, 0).cuboid(-2, -3, -1, 4, 3, 2)
					.uv(7, 0).cuboid(-2.38F, -0.83F, -0.5F, 1, 1, 1, foot)
					.uv(7, 0).cuboid(1.38F, -0.83F, -0.5F, 1, 1, 1, foot),
					ModelTransform.origin(0, 24, -1.5F + 2 * i));
		}
		root.addChild("tail",
				ModelPartBuilder.create().uv(30, 0).cuboid(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F),
				ModelTransform.origin(0.0F, 24.0F, 4.5F));
		return TexturedModelData.of(modelData, 64, 64);
	}

	private static void addFaceSide(ModelPartData head, String side, int sign) {
		// All eight existing palettes share the same eye, cheek and highlight swatches.
		head.addChild(side + "_eye", ModelPartBuilder.create().mirrored(sign > 0)
				.uv(2, 3).cuboid(-0.5F, -1, -0.5F, 1, 2, 1, new Dilation(0, -0.23F, 0))
				.uv(2, 3).cuboid(-0.5F + sign * 0.07F, -1, -0.57F, 1, 2, 1,
						new Dilation(-0.10F, 0, -0.10F))
				.uv(10, 3).cuboid(-0.5F - sign * 0.13F, -0.96F, -0.88F, 1, 1, 1,
						new Dilation(-0.30F, -0.26F, -0.34F)),
				ModelTransform.origin(sign * 1.56F, -0.10F, -2.59F));
		head.addChild(side + "_cheek", ModelPartBuilder.create().uv(0, 4)
				.cuboid(-0.5F, -0.5F, -0.5F, 1, 1, 1, new Dilation(-0.07F, -0.29F, -0.43F)),
				ModelTransform.origin(sign * 1.49F, 1.12F, -2.98F));
		head.addChild(side + "_nub", ModelPartBuilder.create().uv(42, 0).cuboid(-0.5F, -1, -0.5F, 1, 1, 1),
				ModelTransform.of(sign * 1.10F, -1.82F, -1.88F, 0, 0, sign * 0.19F));
	}

	@Override
	public void setAngles(SilkwormEntityRenderState state) {
		super.setAngles(state);
		float time = (state.age % 160 + Math.floorMod(state.animationSeed, 160)) % 160;
		float breath = MathHelper.sin(time * (float) (Math.PI / 20));
		float moving = MathHelper.clamp(state.limbSwingAmplitude * 2.8F, 0, 1);
		float phase = state.limbSwingAnimationProgress * 1.24F;
		float bunch = moving * (0.5F + 0.5F * MathHelper.sin(phase));
		// More bites prolong one chewing motion instead of restarting the face and feelers.
		float chewing = Math.max(state.sinceFeed, state.chewingFor);
		float bite = ease(MathHelper.clamp(chewing / 3, 0, 1))
				* ease(MathHelper.clamp((16 - state.sinceFeed) / 6, 0, 1));
		float chew = bite * (0.5F - 0.5F * MathHelper.cos(chewing * 1.15F));
		float curious = (1 - moving) * (1 - bite) * pulse(time, 51, 64, 76, 94);

		// Compress adjacent segments against shared boundaries so the spine stays joined.
		float start = -2.5F + 0.36F * bunch;
		for (int i = 0; i < segments.length; i++) {
			ModelPart part = segments[i];
			float wave = moving * (0.5F + 0.5F * MathHelper.sin(phase + (i - 1) * 1.28F));
			float length = 2 - 0.35F * wave;
			part.originZ = start + length * 0.5F;
			part.zScale = length * 0.5F + 0.025F;
			part.originY -= (i == 1 ? 0.72F : 0.22F) * wave;
			part.xScale = (i == 1 ? 1.0F : 0.915F) + 0.045F * wave;
			part.yScale = (i == 1 ? 1.04F : 0.98F) + 0.08F * wave + 0.018F * breath;
			start += length;
		}
		tail.originZ = start + 0.94F;
		tail.originX = 0.23F * moving * MathHelper.cos(phase + 1.15F);
		tail.yScale = 1 + 0.035F * breath;

		head.originZ += 0.36F * bunch;
		head.originY -= 0.35F * curious + 0.12F * bunch + 0.055F * breath;
		head.yaw = MathHelper.clamp(state.relativeHeadYaw * 0.005F, -0.20F, 0.20F);
		head.pitch = MathHelper.clamp(state.pitch * 0.0035F, -0.16F, 0.03F)
				- 0.07F - 0.11F * curious + 0.08F * chew + 0.025F * breath;
		head.roll = ((state.animationSeed & 1) == 0 ? 0.105F : -0.105F) * curious;
		float blink = pulse(time, 23, 25, 26, 29) + pulse(time, 105, 107, 108, 111);
		leftEye.yScale = rightEye.yScale = 0.84F * (1 - 0.86F * blink) * (1 - 0.28F * bite);
		rightNub.roll -= 0.09F * breath + 0.23F * pulse(time, 59, 63, 65, 73);
		leftNub.roll += 0.09F * breath + 0.23F * pulse(time, 64, 68, 70, 78);
		leftNub.pitch = rightNub.pitch = 0.17F * chew + 0.12F * bunch;
	}
}

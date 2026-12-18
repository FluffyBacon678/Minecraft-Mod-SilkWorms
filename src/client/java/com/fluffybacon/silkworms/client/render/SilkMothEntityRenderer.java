package com.fluffybacon.silkworms.client.render;

import com.fluffybacon.silkworms.Silkworms;
import com.fluffybacon.silkworms.client.ModModelLayers;
import com.fluffybacon.silkworms.client.model.SilkMothAstraModel;
import com.fluffybacon.silkworms.client.model.SilkMothEntityModel;
import com.fluffybacon.silkworms.client.model.SilkMothRefinedModel;
import com.fluffybacon.silkworms.entity.SilkMothEntity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.WeakHashMap;

import static com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState.DEMO_TICKS;
import static com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState.FLUTTER_TICKS;
import static com.fluffybacon.silkworms.client.AnimationMath.ease;
import static com.fluffybacon.silkworms.client.AnimationMath.pulse;

/** All live moths use Astra. Only the comparison function requests the old model. */
public class SilkMothEntityRenderer
		extends MobEntityRenderer<SilkMothEntity, SilkMothEntityRenderState, SilkMothEntityModel> {
	private static final Identifier ORIGINAL_TEXTURE = Silkworms.id("textures/entity/silk_moth_refined.png");
	private static final Identifier ASTRA_TEXTURE = Silkworms.id("textures/entity/silk_moth_astra.png");
	private static final boolean HORSEMAN = FabricLoader.getInstance().isModLoaded("horseman");
	// A text component distinguishes the display specimen from a pet literally named "Original".
	private static final Text ORIGINAL_DISPLAY = Text.translatableWithFallback("silkworms.compare.original", "Original");
	private final SilkMothRefinedModel originalModel;
	// The renderer is shared. Smooth each moth's pose without retaining unloaded entities.
	private final Map<SilkMothEntity, Motion> motions = new WeakHashMap<>();

	public SilkMothEntityRenderer(EntityRendererFactory.Context context) {
		super(context, new SilkMothAstraModel(context.getPart(ModModelLayers.SILK_MOTH_ASTRA)), 0.15F);
		originalModel = new SilkMothRefinedModel(context.getPart(ModModelLayers.SILK_MOTH_REFINED));
	}

	@Override
	public Identifier getTexture(SilkMothEntityRenderState state) {
		return state.astra ? ASTRA_TEXTURE : ORIGINAL_TEXTURE;
	}

	@Override
	protected RenderLayer getRenderLayer(SilkMothEntityRenderState state, boolean visible,
			boolean translucent, boolean outlined) {
		RenderLayer layer = super.getRenderLayer(state, visible, translucent, outlined);
		if (!HORSEMAN || !visible || translucent) return layer;

		// Horseman 1.7.2 can send even fully opaque mobs through a two-sided
		// translucent pass. Each wing already has a top and an underside.
		// Draw just the facing side and keep the local rider's camera fade.
		Identifier texture = getTexture(state);
		if (layer != RenderLayers.entityTranslucent(texture)) return layer;
		return state.firstPersonMount ? RenderLayers.itemEntityTranslucentCull(texture) : model.getLayer(texture);
	}

	@Override
	protected Box getBoundingBox(SilkMothEntity entity) {
		// Extend only the camera bounds. The spread wings reach beyond the body hitbox,
		// particularly when a tamed moth banks at the edge of the screen.
		double scale = entity.getScale();
		return super.getBoundingBox(entity).expand(0.65 * scale, 0.35 * scale, 0.65 * scale);
	}

	@Override
	public void render(SilkMothEntityRenderState state, MatrixStack matrices,
			OrderedRenderCommandQueue queue, CameraRenderState camera) {
		if (state.astra) {
			super.render(state, matrices, queue, camera);
			return;
		}
		// The renderer is shared. Limit the old model to this comparison draw.
		SilkMothEntityModel active = model;
		try {
			model = originalModel;
			super.render(state, matrices, queue, camera);
		} finally {
			model = active;
		}
	}

	@Override
	public SilkMothEntityRenderState createRenderState() {
		return new SilkMothEntityRenderState();
	}

	@Override
	public void updateRenderState(SilkMothEntity entity, SilkMothEntityRenderState state, float tickProgress) {
		super.updateRenderState(entity, state, tickProgress);
		state.carryingRider = entity.hasPassengers();
		state.firstPersonMount = HORSEMAN && state.carryingRider && isFirstPersonMount(entity);
		state.saddled = entity.hasSaddleEquipped();
		boolean display = !entity.isTamed() && !state.carryingRider && entity.isAiDisabled() && entity.hasNoGravity();
		state.astra = !display || !ORIGINAL_DISPLAY.equals(entity.getCustomName());
		state.demo = display && nameEquals(entity, "Astra Demo");
		if (!state.astra) return;

		state.animationSeed = state.demo ? 0 : entity.getUuid().hashCode();
		Motion motion = motions.computeIfAbsent(entity, key -> new Motion());
		if (state.demo) {
			motion.preview(state);
			return;
		}
		boolean grounded = !state.carryingRider && entity.isOnGround()
				&& (!entity.hasNoGravity() || !entity.areWingsActive());
		// Use the same displacement as vanilla's visual interpolation, including remote mobs.
		motion.sample(state, grounded,
				entity.getX() - entity.lastRenderX, entity.getY() - entity.lastRenderY,
				entity.getZ() - entity.lastRenderZ, entity.bodyYaw - entity.lastBodyYaw);
		motion.noticeLeaves(entity, state, tickProgress);
		motion.feed(state, entity.getLastFeedAnimationTick());
	}

	private static boolean isFirstPersonMount(SilkMothEntity entity) {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player != null && client.player.getVehicle() == entity && client.options.getPerspective().isFirstPerson();
	}

	/** Critically damped response to one target. Preserve velocity when the target changes. */
	private static final class Damped {
		private static final float RATE = 0.80F;
		private float value;
		private float velocity;

		float follow(float target, float dt, float decay) {
			if (decay == 0) {
				velocity = 0;
				return value = target;
			}
			if (dt == 0) return value;
			float offset = value - target;
			float step = (velocity + RATE * offset) * dt;
			velocity = (velocity - RATE * step) * decay;
			value = target + (offset + step) * decay;
			return value;
		}
	}

	private static final class Motion {
		private float lastAge = -1;
		private float elapsed;
		private float decay;
		private float landing;
		private float stillness;
		private float quietTicks;
		private final Damped travel = new Damped();
		private final Damped bank = new Damped();
		private final Damped climb = new Damped();
		private float lastLook = -100;
		private int leafHolder = -1;
		private final Damped interest = new Damped();
		private final Damped leafYaw = new Damped();
		private final Damped leafPitch = new Damped();
		private int lastFeed = -100;
		private float flutterStart = -100;
		private boolean repeatFlutter;

		// Check visibility only four times a second, but follow the interpolated movement in between.
		void noticeLeaves(SilkMothEntity entity, SilkMothEntityRenderState state, float partial) {
			if (lastAge - lastLook >= 5 || lastAge < lastLook) {
				lastLook = lastAge;
				leafHolder = -1;
				if (!state.carryingRider && state.travel < 0.65F) {
					PlayerEntity player;
					if (entity.isTamed()) {
						// Match the companion's food call without scanning every player's hands.
						player = entity.getOwner() instanceof PlayerEntity owner
								&& owner.squaredDistanceTo(entity) < 25 && !owner.isSpectator()
								&& owner.isAlive() && owner.isHolding(Items.CHERRY_LEAVES) ? owner : null;
					} else {
						player = entity.getEntityWorld().getClosestPlayer(
								entity.getX(), entity.getY(), entity.getZ(), 5,
								p -> p instanceof PlayerEntity candidate && !candidate.isSpectator()
										&& candidate.isAlive() && candidate.isHolding(Items.CHERRY_LEAVES));
					}
					if (player != null && entity.canSee(player)) leafHolder = player.getId();
				}
			}
			boolean looking = false;
			float yaw = 0;
			float pitch = 0;
			if (leafHolder != -1 && entity.getEntityWorld().getEntityById(leafHolder) instanceof PlayerEntity player
					&& player.isHolding(Items.CHERRY_LEAVES) && !state.carryingRider) {
				double dx = MathHelper.lerp(partial, player.lastRenderX, player.getX()) - state.x;
				double dz = MathHelper.lerp(partial, player.lastRenderZ, player.getZ()) - state.z;
				float angle = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - state.bodyYaw);
				if (Math.abs(angle) < 85) {
					looking = true;
					yaw = MathHelper.clamp(angle * 0.012F, -0.40F, 0.40F);
					double dy = MathHelper.lerp(partial, player.lastRenderY, player.getY()) - state.y
							+ (player.getEyeY() - player.getY()) - 0.45 - (entity.getEyeY() - entity.getY());
					pitch = MathHelper.clamp((float) -Math.atan2(dy, Math.hypot(dx, dz)), -0.23F, 0.23F);
				}
			}
			state.interest = interest.follow(looking ? 1 : 0, elapsed, decay);
			state.leafYaw = leafYaw.follow(yaw, elapsed, decay);
			state.leafPitch = leafPitch.follow(pitch, elapsed, decay);
		}

		// Finish the current hop before replaying it. Several rapid feeds queue at most one repeat.
		void feed(SilkMothEntityRenderState state, int feedTick) {
			if (repeatFlutter && lastAge - flutterStart >= FLUTTER_TICKS) {
				flutterStart += FLUTTER_TICKS;
				repeatFlutter = false;
			}
			if (feedTick > lastFeed) {
				lastFeed = feedTick;
				if (lastAge - flutterStart < FLUTTER_TICKS) {
					repeatFlutter = true;
				} else {
					// Start a late feed cue at the last visible pose.
					flutterStart = elapsed >= 8 ? feedTick : Math.max(feedTick, lastAge - elapsed);
				}
			}
			state.sinceFeed = lastAge - flutterStart;
		}

		// Evaluate the demonstration directly so every frame rate and every loop hits the same poses.
		void preview(SilkMothEntityRenderState state) {
			float t = state.age % DEMO_TICKS;
			state.demo = true;
			state.travel = pulse(t, 54, 62, 101, 108);
			state.bank = 0.91F * (pulse(t, 56, 63, 66, 73) - pulse(t, 88, 95, 99, 106));
			state.climb = 0.85F * pulse(t, 54, 59, 68, 73) - 0.80F * pulse(t, 92, 97, 105, 111);
			state.resting = pulse(t, 106, 114, 223, 229);
			// Fit grooming, nap, stretch and refold in the demo's shorter rest.
			state.quietTicks = MathHelper.clamp((t - 106) * 1.44F, 0, 168);
			state.stillness = 1;
			state.interest = pulse(t, 4, 13, 31, 39);
			state.leafYaw = 0.28F * MathHelper.sin(t * 0.15F);
			state.leafPitch = -0.15F;
			state.sinceFeed = t < 34 ? 100 : t - 34;
		}

		void sample(SilkMothEntityRenderState state, boolean grounded,
				double dx, double dy, double dz, float turn) {
			// Follow game time so a pause or a second render pass can't advance the pose.
			state.demo = false;
			// The inventory can draw tick N+1 before the world draws N+partial.
			// Ignore that sub-tick rewind without losing an entire resting cycle.
			float delta = state.age - lastAge;
			elapsed = lastAge < 0 || delta < -1 ? 8 : Math.max(0, delta);
			if (elapsed > 0) lastAge = state.age;
			decay = elapsed >= 8 ? 0 : (float) Math.exp(-Damped.RATE * elapsed);
			landing = MathHelper.clamp(landing + (grounded ? elapsed / 8 : -elapsed / 4), 0, 1);
			state.resting = ease(landing);

			double horizontal = dx * dx + dz * dz;
			// Let the leg and antenna return together if walking or takeoff interrupts a brush.
			if (grounded && horizontal <= 0.0004) {
				quietTicks = elapsed >= 8 ? 0 : quietTicks + elapsed;
				stillness = Math.min(1, stillness + elapsed / 6);
			} else {
				stillness = Math.max(0, stillness - elapsed / 6);
				if (stillness == 0) quietTicks = 0;
			}
			state.quietTicks = quietTicks;
			state.stillness = ease(stillness);
			boolean flying = !grounded && horizontal + dy * dy < 4; // Ignore teleports.
			float speed = flying ? MathHelper.clamp(((float) Math.sqrt(horizontal) - 0.01F) / 0.30F, 0, 1) : 0;
			float lean = MathHelper.clamp(MathHelper.wrapDegrees(turn) / 12, -1, 1) * Math.min(1, speed * 2);
			float rise = flying ? MathHelper.clamp((float) dy / 0.20F, -1, 1) : 0;
			state.travel = travel.follow(speed, elapsed, decay);
			state.bank = bank.follow(lean, elapsed, decay);
			state.climb = climb.follow(rise, elapsed, decay);
		}
	}
}

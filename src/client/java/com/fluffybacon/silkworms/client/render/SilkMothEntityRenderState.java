package com.fluffybacon.silkworms.client.render;

import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/** Client-only pose inputs. Each draw gets its own snapshot. */
public class SilkMothEntityRenderState extends LivingEntityRenderState {
	public static final int DEMO_TICKS = 240;
	public static final int FLUTTER_TICKS = 20;

	public boolean saddled;
	public boolean astra = true;
	public boolean demo;
	public boolean carryingRider;
	public boolean firstPersonMount;
	public int animationSeed;
	public float resting;
	/** Horizontal speed (0..1), right turn and ascent (both -1..1). */
	public float travel;
	public float bank;
	public float climb;
	public float interest;
	public float leafYaw;
	public float leafPitch;
	public float sinceFeed = 100;
	public float quietTicks;
	public float stillness = 1;
}

package com.fluffybacon.silkworms.client.render;

import com.fluffybacon.silkworms.entity.SilkwormVariant;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/** Per-draw values, including a stable offset so groups do not all blink together. */
public class SilkwormEntityRenderState extends LivingEntityRenderState {
	public SilkwormVariant variant = SilkwormVariant.CREAM;
	public int animationSeed;
	public float chewingFor;
	public float sinceFeed = 100;
}

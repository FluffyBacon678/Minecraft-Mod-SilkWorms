package com.fluffybacon.silkworms.client;

/** Shared timing curves for client poses. */
public final class AnimationMath {
	private AnimationMath() {}

	/** Blend from 0 to 1 with stationary endpoints. */
	public static float ease(float t) {
		return t * t * (3 - 2 * t);
	}

	/** Smooth rise, hold and fall in game ticks, including partial ticks. */
	public static float pulse(float time, float start, float peak, float release, float end) {
		if (time <= start || time >= end) return 0;
		if (time < peak) return ease((time - start) / (peak - start));
		if (time > release) return ease((end - time) / (end - release));
		return 1;
	}
}

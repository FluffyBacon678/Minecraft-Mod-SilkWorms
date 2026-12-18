package com.fluffybacon.silkworms.client;

import com.fluffybacon.silkworms.SilkwormsConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

/** Keep the two main groups side by side, even at the minimum 320 x 240 GUI size. */
public class SilkwormsConfigScreen extends Screen {
	private static final int ROW = 23;
	private final Screen parent;
	private int top;
	private int columnWidth;

	public SilkwormsConfigScreen(Screen parent) {
		super(Text.translatable("silkworms.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		SilkwormsConfig config = SilkwormsConfig.get();
		top = Math.max(0, (height - 240) / 2);
		columnWidth = Math.min(200, (width - 20) / 2);
		int left = width / 2 - 4 - columnWidth;
		int right = width / 2 + 4;
		int y = top + 46;
		slider(left, y, "grass_plants_required", 1, 10,
				config.grassPlantsRequired, value -> config.grassPlantsRequired = value);
		slider(left, y + ROW, "eat_cooldown_min", 2, 60,
				config.eatCooldownMinSeconds, value -> config.eatCooldownMinSeconds = value);
		slider(left, y + 2 * ROW, "eat_cooldown_max", 2, 120,
				config.eatCooldownMaxSeconds, value -> config.eatCooldownMaxSeconds = value);
		slider(left, y + 3 * ROW, "cocoon_growth", 10, 600,
				config.cocoonGrowthSeconds, value -> config.cocoonGrowthSeconds = value);
		slider(left, y + 4 * ROW, "moth_lifetime", 30, 1200,
				config.silkMothLifetimeSeconds, value -> config.silkMothLifetimeSeconds = value);

		slider(right, y, "silkworm_ambient_delay", 3, 120,
				config.silkwormAmbientDelaySeconds, value -> config.silkwormAmbientDelaySeconds = value);
		slider(right, y + ROW, "moth_ambient_delay", 3, 120,
				config.silkMothAmbientDelaySeconds, value -> config.silkMothAmbientDelaySeconds = value);
		slider(right, y + 2 * ROW, "sound_volume", 0, 200,
				config.mobSoundVolumePercent, value -> config.mobSoundVolumePercent = value);
		var volumeToggle = addDrawableChild(CyclingButtonWidget.onOffBuilder(config.independentSoundVolume)
				.build(right, y + 3 * ROW, columnWidth, 20, Text.translatable("silkworms.config.independent_volume"),
						(button, value) -> config.independentSoundVolume = value));
		volumeToggle.setTooltip(Tooltip.of(Text.translatable("silkworms.config.independent_volume.tip")));
		slider(right, y + 4 * ROW, "trail_density", 0, 200,
				config.silkTrailDensityPercent, value -> config.silkTrailDensityPercent = value);

		addDrawableChild(CyclingButtonWidget.onOffBuilder(config.naturalSilkwormSpawning)
				.build(width / 2 - 100, top + 182, 200, 20, Text.translatable("silkworms.config.natural_spawning"),
						(button, value) -> config.naturalSilkwormSpawning = value));
		addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, button -> close())
				.dimensions(width / 2 - 100, top + 212, 200, 20).build());
	}

	private void slider(int x, int y, String key, int min, int max, int current, IntConsumer setter) {
		addDrawableChild(new IntSliderWidget(x, y, columnWidth, "silkworms.config." + key, min, max, current, setter));
	}

	@Override
	public void close() {
		SilkwormsConfig.get().sanitizeAndSave();
		if (this.client != null) {
			this.client.setScreen(this.parent);
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		super.render(context, mouseX, mouseY, deltaTicks);
		int center = width / 2;
		int offset = columnWidth / 2 + 4;
		context.drawCenteredTextWithShadow(textRenderer, title, center, top + 12, 0xFFFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable("silkworms.config.section.lifecycle"),
				center - offset, top + 32, 0xFFEADFC6);
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable("silkworms.config.section.sounds"),
				center + offset, top + 32, 0xFFEADFC6);
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable("silkworms.config.section.world"),
				center, top + 169, 0xFFEADFC6);
	}

	/** A slider over an integer range with a labelled value. */
	private static class IntSliderWidget extends SliderWidget {
		private final String translationKey;
		private final int min;
		private final int max;
		private final IntConsumer setter;

		IntSliderWidget(int x, int y, int width, String translationKey, int min, int max, int current, IntConsumer setter) {
			super(x, y, width, 20, Text.empty(), (current - min) / (double) (max - min));
			this.translationKey = translationKey;
			this.min = min;
			this.max = max;
			this.setter = setter;
			updateMessage();
		}

		private int intValue() {
			return (int) Math.round(this.min + this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			setMessage(Text.translatable(this.translationKey).append(": " + intValue()));
		}

		@Override
		protected void applyValue() {
			this.setter.accept(intValue());
		}
	}
}

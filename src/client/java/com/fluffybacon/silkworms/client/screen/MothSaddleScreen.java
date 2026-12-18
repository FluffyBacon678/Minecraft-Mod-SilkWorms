package com.fluffybacon.silkworms.client.screen;

import com.fluffybacon.silkworms.entity.SilkMothEntity;
import com.fluffybacon.silkworms.screen.MothSaddleScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** One vanilla saddle slot beside a live view of the owner's moth. */
public class MothSaddleScreen extends HandledScreen<MothSaddleScreenHandler> {
	// Vanilla-ish container palette: a raised light-gray panel with recessed,
	// beveled slots so it reads like a normal Minecraft inventory.
	private static final int PANEL_BASE = 0xFFC6C6C6;
	private static final int PANEL_LIGHT = 0xFFFFFFFF;
	private static final int PANEL_DARK = 0xFF555555;
	private static final int SLOT_FILL = 0xFF8B8B8B;
	private static final int SLOT_DARK = 0xFF373737;
	private static final int SLOT_LIGHT = 0xFFFFFFFF;
	private static final int PREVIEW_FILL = 0xFF1E1E1E;

	// Entity render scale in the preview box; the moth's own SCALE attribute
	// (2x when tamed) is normalised by drawEntity, so this just frames it.
	private static final int PREVIEW_ENTITY_SIZE = 40;

	// Leave room for both outstretched wings while keeping the label clear.
	private static final int PREVIEW_X1 = 28;
	private static final int PREVIEW_Y1 = 18;
	private static final int PREVIEW_X2 = 124;
	private static final int PREVIEW_Y2 = 70;

	public MothSaddleScreen(MothSaddleScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 166;
	}

	@Override
	protected void init() {
		super.init();
		// Vanilla container defaults: title top-left, "Inventory" label at
		// backgroundHeight-94 — exactly where the horse screen places them
		// (set after super.init() so these win over any framework override).
		this.titleX = 8;
		this.playerInventoryTitleY = this.backgroundHeight - 94;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int left = (this.width - this.backgroundWidth) / 2;
		int top = (this.height - this.backgroundHeight) / 2;
		int right = left + this.backgroundWidth;
		int bottom = top + this.backgroundHeight;

		// Raised panel: 1px light on the top/left, 1px dark on the bottom/right,
		// base gray inside — the classic beveled container look.
		context.fill(left, top, right, bottom, PANEL_DARK);
		context.fill(left, top, right - 1, bottom - 1, PANEL_LIGHT);
		context.fill(left + 1, top + 1, right - 1, bottom - 1, PANEL_BASE);

		// Dark, recessed preview box (like the horse model area).
		drawInsetBox(context, left + PREVIEW_X1, top + PREVIEW_Y1,
				left + PREVIEW_X2, top + PREVIEW_Y2, PREVIEW_FILL);
		// Render the live moth inside it (reflects its saddle/harness state),
		// using the vanilla entity-in-inventory helper. Null only if the entity
		// couldn't be resolved client-side (out of range) -> box stays empty.
		SilkMothEntity moth = this.handler.getMoth();
		if (moth != null) {
			InventoryScreen.drawEntity(context,
					left + PREVIEW_X1, top + PREVIEW_Y1, left + PREVIEW_X2, top + PREVIEW_Y2,
					PREVIEW_ENTITY_SIZE, 0.0625F, (float) mouseX, (float) mouseY, moth);
		}

		// Subtle leash-status indicator in the blank right-side panel: a small
		// lead icon + "Leashed" when the moth is on a lead, nothing otherwise.
		// Visual only — it reads the synced isLeashed() flag and never stores a
		// lead or changes vanilla lead attach/detach.
		if (moth != null && moth.isLeashed()) {
			Text label = Text.translatable("silkworms.moth.leashed");
			context.drawItem(Items.LEAD.getDefaultStack(), left + 140, top + 26);
			context.drawText(this.textRenderer, label,
					left + 148 - textRenderer.getWidth(label) / 2, top + 46, 0xFF555555, false);
		}

		for (Slot slot : handler.slots) {
			drawSlot(context, left + slot.x, top + slot.y);
		}
	}

	/**
	 * Draws one recessed, beveled 18x18 slot cell whose 16x16 interior sits at
	 * (innerX, innerY) — matching where {@link net.minecraft.screen.slot.Slot}
	 * renders its item. Dark on the top/left, light on the bottom/right.
	 */
	private void drawSlot(DrawContext context, int innerX, int innerY) {
		context.fill(innerX - 1, innerY - 1, innerX + 17, innerY + 17, SLOT_DARK);
		context.fill(innerX, innerY, innerX + 17, innerY + 17, SLOT_LIGHT);
		context.fill(innerX, innerY, innerX + 16, innerY + 16, SLOT_FILL);
	}

	/** A larger recessed box with the same inset bevel as a slot. */
	private void drawInsetBox(DrawContext context, int x1, int y1, int x2, int y2, int fill) {
		context.fill(x1, y1, x2, y2, SLOT_DARK);
		context.fill(x1 + 1, y1 + 1, x2, y2, SLOT_LIGHT);
		context.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		this.drawMouseoverTooltip(context, mouseX, mouseY);
	}
}

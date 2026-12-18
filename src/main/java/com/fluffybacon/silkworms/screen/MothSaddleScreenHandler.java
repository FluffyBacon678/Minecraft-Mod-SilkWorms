package com.fluffybacon.silkworms.screen;

import com.fluffybacon.silkworms.entity.SilkMothEntity;
import com.fluffybacon.silkworms.registry.ModScreenHandlers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A tiny one-slot equipment screen for a tamed silk moth: exactly one saddle
 * slot plus the player's inventory. Backed by the moth's own 1-slot saddle
 * inventory on the server; on the client it is built with a throwaway
 * {@link SimpleInventory} and the slot contents arrive through vanilla's normal
 * screen-handler sync. The only custom data sent is the moth's entity id (via
 * the extended type in {@link ModScreenHandlers}) so the client can resolve the
 * moth and render it in the preview box.
 */
public class MothSaddleScreenHandler extends ScreenHandler {
	private static final Identifier EMPTY_SADDLE = Identifier.ofVanilla("container/slot/saddle");
	private final Inventory saddleInventory;
	/** The moth this screen belongs to; resolved from the synced entity id on
	 * the client, or the real entity on the server. Null only if resolution
	 * failed (entity out of range) — the screen then shows an empty preview. */
	@Nullable
	private final SilkMothEntity moth;

	/**
	 * Client-side factory: resolves the moth from the synced entity id using the
	 * player's own world, so no {@code MinecraftClient} reference is needed.
	 */
	public static MothSaddleScreenHandler createClient(int syncId, PlayerInventory playerInventory,
			Integer mothEntityId) {
		Entity entity = playerInventory.player.getEntityWorld().getEntityById(mothEntityId);
		SilkMothEntity moth = entity instanceof SilkMothEntity silkMoth ? silkMoth : null;
		return new MothSaddleScreenHandler(syncId, playerInventory, new SimpleInventory(1), moth);
	}

	/** The moth being equipped, for the preview render (may be null). */
	@Nullable
	public SilkMothEntity getMoth() {
		return this.moth;
	}

	/** Server-side constructor, wired to the moth's real saddle inventory. */
	public MothSaddleScreenHandler(int syncId, PlayerInventory playerInventory,
			Inventory saddleInventory, @Nullable SilkMothEntity moth) {
		super(ModScreenHandlers.MOTH_SADDLE, syncId);
		this.saddleInventory = saddleInventory;
		this.moth = moth;
		saddleInventory.onOpen(playerInventory.player);

		this.addSlot(new Slot(saddleInventory, 0, 8, 18) {
			@Override
			public boolean canInsert(ItemStack stack) {
				return stack.isOf(Items.SADDLE);
			}

			@Override
			public int getMaxItemCount() {
				return 1;
			}

			@Override
			public Identifier getBackgroundSprite() {
				return EMPTY_SADDLE;
			}
		});
		this.addPlayerSlots(playerInventory, 8, 84);
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		if (this.moth == null) {
			return true; // client instance: server stays authoritative
		}
		return this.moth.isAlive() && !this.moth.isRemoved()
				&& this.moth.isOwner(player)
				&& player.squaredDistanceTo(this.moth) < 64.0
				&& this.saddleInventory.canPlayerUse(player);
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int index) {
		if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot != null && slot.hasStack()) {
			ItemStack inSlot = slot.getStack();
			moved = inSlot.copy();
			if (index == 0) {
				// Saddle slot -> player inventory.
				if (!this.insertItem(inSlot, 1, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (inSlot.isOf(Items.SADDLE)) {
				// Player inventory -> saddle slot (only saddles).
				if (!this.insertItem(inSlot, 0, 1, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				return ItemStack.EMPTY;
			}
			if (inSlot.isEmpty()) {
				slot.setStack(ItemStack.EMPTY);
			} else {
				slot.markDirty();
			}
			if (inSlot.getCount() == moved.getCount()) {
				return ItemStack.EMPTY;
			}
			slot.onTakeItem(player, inSlot);
		}
		return moved;
	}

	@Override
	public void onClosed(PlayerEntity player) {
		super.onClosed(player);
		this.saddleInventory.onClose(player);
	}
}

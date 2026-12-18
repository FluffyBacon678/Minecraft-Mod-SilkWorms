package com.fluffybacon.silkworms.client.model;

import com.fluffybacon.silkworms.client.render.SilkMothEntityRenderState;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.Direction;

import java.util.Set;

/** Shared by the animated moth and the reference model used in the comparison command. */
public abstract class SilkMothEntityModel extends EntityModel<SilkMothEntityRenderState> {
	private static final Set<Direction> SHEET_FACES = Set.of(Direction.DOWN, Direction.UP);
	private static final float SHEET_THICKNESS = 1.0F / 16.0F;
	private final ModelPart saddle;

	protected SilkMothEntityModel(ModelPart root) {
		super(root, RenderLayers::entityCutout);
		saddle = root.getChild("saddle");
	}

	// Mount transparency mods can replace the cutout layer with a two-sided pass.
	// Keep the upper surface in place for rider clearance and offset only the
	// underside. Omit edge strips that would sample unrelated atlas pixels.
	protected static ModelPartBuilder sheet(ModelPartBuilder part, float x, float y, float z, int width, int depth) {
		return part.cuboid(x, y, z, width, SHEET_THICKNESS, depth, SHEET_FACES);
	}

	@Override
	public void setAngles(SilkMothEntityRenderState state) {
		super.setAngles(state);
		// The model is reused for wild and tamed moths, even within the same frame.
		saddle.visible = state.saddled;
	}
}

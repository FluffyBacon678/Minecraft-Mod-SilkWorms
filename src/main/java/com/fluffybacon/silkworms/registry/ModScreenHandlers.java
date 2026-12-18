package com.fluffybacon.silkworms.registry;

import com.fluffybacon.silkworms.Silkworms;
import com.fluffybacon.silkworms.screen.MothSaddleScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * The moth's saddle-equipment screen handler type. An extended type carrying a
 * single {@code VAR_INT} — the moth's entity id — so the client screen can look
 * the moth up and render it in the preview box; the saddle stack itself still
 * rides in on vanilla's normal slot sync. That entity id is the only custom
 * data sent. The client {@code HandledScreens.register} is opened by Fabric's
 * transitive access wideners, so no access widener of our own is required.
 */
public final class ModScreenHandlers {
	public static ExtendedScreenHandlerType<MothSaddleScreenHandler, Integer> MOTH_SADDLE;

	private ModScreenHandlers() {
	}

	public static void register() {
		MOTH_SADDLE = Registry.register(Registries.SCREEN_HANDLER, Silkworms.id("moth_saddle"),
				new ExtendedScreenHandlerType<>(MothSaddleScreenHandler::createClient, PacketCodecs.VAR_INT));
	}
}

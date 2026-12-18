package com.fluffybacon.silkworms.registry;

import com.fluffybacon.silkworms.Silkworms;
import com.fluffybacon.silkworms.SilkwormsConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Original voice events and player-only sound checks. */
public final class ModSounds {
	public static final SoundEvent SILKWORM_AMBIENT = register("entity.silkworm.ambient");
	public static final SoundEvent SILKWORM_HURT = register("entity.silkworm.hurt");
	public static final SoundEvent SILKWORM_DEATH = register("entity.silkworm.death");
	public static final SoundEvent SILK_MOTH_AMBIENT = register("entity.silk_moth.ambient");
	public static final SoundEvent SILK_MOTH_HURT = register("entity.silk_moth.hurt");
	public static final SoundEvent SILK_MOTH_DEATH = register("entity.silk_moth.death");

	private static final Map<UUID, Preview> previews = new HashMap<>();

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = Silkworms.id(name);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (SilkwormsConfig.get().soundSelfTestOnJoin) {
				previews.put(handler.getPlayer().getUuid(), new Preview(60, List.of(SILK_MOTH_AMBIENT, SILKWORM_AMBIENT)));
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> previews.remove(handler.getPlayer().getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> previews.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!previews.isEmpty()) {
				previews.entrySet().removeIf(entry -> entry.getValue().tick(server.getPlayerManager().getPlayer(entry.getKey())));
			}
		});
	}

	public static void testSounds(ServerPlayerEntity player) {
		previews.put(player.getUuid(), new Preview(1, List.of(SILKWORM_AMBIENT, SILKWORM_HURT, SILKWORM_DEATH,
				SILK_MOTH_AMBIENT, SILK_MOTH_HURT, SILK_MOTH_DEATH)));
	}

	/** Space the clips out so the individual calls can be heard and identified. */
	private static final class Preview {
		private final List<SoundEvent> clips;
		private int delay;
		private int next;

		Preview(int delay, List<SoundEvent> clips) {
			this.delay = delay;
			this.clips = clips;
		}

		boolean tick(ServerPlayerEntity player) {
			if (player == null || player.isDisconnected()) return true;
			if (--delay > 0) return false;
			SilkwormsConfig config = SilkwormsConfig.get();
			if (config.mobSoundVolumePercent == 0) return true;
			SoundEvent sound = clips.get(next++);
			SoundCategory category = config.independentSoundVolume ? SoundCategory.MASTER : SoundCategory.NEUTRAL;
			player.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(sound), category,
					player.getX(), player.getY(), player.getZ(), config.soundVolume(), 1.0F, player.getRandom().nextLong()));
			player.sendMessage(Text.literal("[Silkworms] " + sound.id().getPath()), true);
			delay = 30;
			return next >= clips.size();
		}
	}
}

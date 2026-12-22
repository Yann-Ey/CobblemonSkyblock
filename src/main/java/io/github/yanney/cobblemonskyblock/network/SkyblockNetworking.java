package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.config.SetupMenu;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Paquets : menu des réglages, barre de boss et repère, scènes et notifications. */
public final class SkyblockNetworking {
    private SkyblockNetworking() {}

    public static void register() {
        PayloadTypeRegistry.playS2C().register(OpenSetupPayload.TYPE, OpenSetupPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HudPayload.TYPE, HudPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ScenePayload.TYPE, ScenePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NoticePayload.TYPE, NoticePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveSetupPayload.TYPE, SaveSetupPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SaveSetupPayload.TYPE, (payload, context) ->
                context.server().execute(() -> SetupMenu.receive(context.player(), payload)));
    }
}

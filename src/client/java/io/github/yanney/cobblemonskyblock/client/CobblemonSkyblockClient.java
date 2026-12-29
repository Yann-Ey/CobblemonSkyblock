package io.github.yanney.cobblemonskyblock.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.network.NoticePayload;
import io.github.yanney.cobblemonskyblock.network.OpenSetupPayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload;
import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import org.lwjgl.glfw.GLFW;

/** Côté client : faisceau de la météorite, menu, barre de boss, repère, scènes et notifications. */
public final class CobblemonSkyblockClient implements ClientModInitializer {
    static final KeyMapping HUD_KEY = new KeyMapping("key.cobblemonskyblock.hud", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H, "key.categories.cobblemonskyblock");

    @Override
    public void onInitializeClient() {
        BattleKey.register();
        CobbleMiner.register();
        BlockEntityRenderers.register(ModBlocks.METEOR_BEAM_ENTITY, context -> new MeteorBeamRenderer());
        ClientPlayNetworking.registerGlobalReceiver(OpenSetupPayload.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(new SetupScreen(payload))));
        ClientPlayNetworking.registerGlobalReceiver(HudPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ClientHud.hud = payload));
        ClientPlayNetworking.registerGlobalReceiver(ScenePayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    Scenes.play(payload);
                    BrollMarks.scene(payload);
                }));
        ClientPlayNetworking.registerGlobalReceiver(NoticePayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    Notices.add(payload);
                    BrollMarks.notice(payload);
                }));
        KeyBindingHelper.registerKeyBinding(HUD_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (HUD_KEY.consumeClick()) {
                ClientHud.toggle();
            }
        });
        WorldRenderEvents.LAST.register(IslandHud::captureCamera);
        HudRenderCallback.EVENT.register(IslandHud::render);
        HudRenderCallback.EVENT.register(Scenes::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientHud.disconnect());
    }
}

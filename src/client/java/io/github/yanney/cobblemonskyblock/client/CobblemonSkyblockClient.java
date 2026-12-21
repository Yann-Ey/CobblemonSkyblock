package io.github.yanney.cobblemonskyblock.client;

import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class CobblemonSkyblockClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModBlocks.METEOR_BEAM_ENTITY, context -> new MeteorBeamRenderer());
    }
}

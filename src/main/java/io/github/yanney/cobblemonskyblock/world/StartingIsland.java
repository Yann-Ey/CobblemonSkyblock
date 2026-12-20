package io.github.yanney.cobblemonskyblock.world;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Pose le bloc de départ (le « one block ») au tout premier lancement d'un monde One Block.
 *
 * <p>Le bloc n'est posé qu'une seule fois par monde : un drapeau est sauvegardé avec le monde
 * ({@link IslandState}). Sans lui, le bloc réapparaîtrait à chaque relance si le joueur l'avait cassé,
 * ce qui casserait la règle « pas de filet ».</p>
 */
public final class StartingIsland {

    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_island";

    private StartingIsland() {
    }

    /** Branche l'événement de démarrage du serveur (solo compris : le solo est un serveur intégré). */
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(StartingIsland::placeIfNeeded);
    }

    /**
     * Pose le bloc d'herbe et place le point d'apparition dessus, seulement si le monde utilise
     * notre générateur vide (on ne touche jamais à un monde normal) et si ce n'est pas déjà fait.
     */
    private static void placeIfNeeded(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return;
        }
        IslandState state = overworld.getDataStorage().computeIfAbsent(IslandState.FACTORY, SAVE_NAME);
        if (state.placed) {
            return;
        }

        SkyblockConfig config = SkyblockConfig.get();
        BlockPos pos = new BlockPos(0, config.startY, 0);
        overworld.setBlockAndUpdate(pos, resolveBlock(config.startBlock, Blocks.GRASS_BLOCK).defaultBlockState());
        // Le joueur apparaît debout sur le bloc, au centre.
        overworld.setDefaultSpawnPos(pos.above(), 0.0F);

        state.placed = true;
        state.setDirty();
        CobblemonSkyblock.LOGGER.info("Bloc de départ posé en {}", pos);
    }

    /**
     * Lit un identifiant de bloc de la config, avec un bloc de secours si l'identifiant est faux.
     *
     * @param id       identifiant écrit dans la config
     * @param fallback bloc utilisé si l'identifiant n'existe pas
     * @return le bloc à poser
     */
    static Block resolveBlock(String id, Block fallback) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null || !BuiltInRegistries.BLOCK.containsKey(location)) {
            CobblemonSkyblock.LOGGER.warn("Bloc inconnu dans la config : {}, on utilise {}", id, fallback);
            return fallback;
        }
        return BuiltInRegistries.BLOCK.get(location);
    }

    /** Ce qui est sauvegardé avec le monde : le bloc de départ a-t-il déjà été posé ? */
    static final class IslandState extends SavedData {

        static final SavedData.Factory<IslandState> FACTORY =
                new SavedData.Factory<>(IslandState::new, IslandState::load, null);

        boolean placed;

        static IslandState load(CompoundTag tag, HolderLookup.Provider registries) {
            IslandState state = new IslandState();
            state.placed = tag.getBoolean("placed");
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("placed", placed);
            return tag;
        }
    }
}

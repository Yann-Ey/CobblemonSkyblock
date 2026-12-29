package io.github.yanney.cobblemonskyblock;

import io.github.yanney.cobblemonskyblock.command.OneBlockCommand;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Hud;
import io.github.yanney.cobblemonskyblock.network.SkyblockNetworking;
import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.pokemon.DropsToPlayer;
import io.github.yanney.cobblemonskyblock.pokemon.RareDrops;
import io.github.yanney.cobblemonskyblock.spawning.SpawnBalance;
import io.github.yanney.cobblemonskyblock.temple.TemplePlacer;
import io.github.yanney.cobblemonskyblock.player.StarterKit;
import io.github.yanney.cobblemonskyblock.world.NetherArrival;
import io.github.yanney.cobblemonskyblock.world.StartingIsland;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Point d'entrée du mod « Cobblemon One Block ».
 *
 * <p>Le principe du mod (voir {@code docs/conception.md}) : le joueur démarre sur un seul bloc
 * d'herbe au-dessus du vide, et tout ce qu'il obtient vient des Pokémon de Cobblemon. Ce fichier
 * ne contient aucune logique de jeu : il se contente de brancher chaque système au bon moment.</p>
 */
public final class CobblemonSkyblock implements ModInitializer {

    /** Identifiant du mod, utilisé pour les ressources, les données et les traductions. */
    public static final String MOD_ID = "cobblemonskyblock";

    /** Logger commun du mod (ne jamais utiliser System.out). */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Construit un identifiant dans l'espace de noms du mod, par exemple {@code cobblemonskyblock:void}.
     *
     * @param path chemin de la ressource
     * @return l'identifiant complet
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SkyblockConfig.load();

        // Le générateur « vide » doit être enregistré avant le chargement des mondes :
        // les fichiers JSON du type de monde (world_preset) et de la dimension Espace y font référence.
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("void"), VoidChunkGenerator.CODEC);

        ModBlocks.init();
        SkyblockNetworking.register();
        StartingIsland.register();
        StarterKit.register();
        NetherArrival.register();
        io.github.yanney.cobblemonskyblock.world.StuckRescue.register();
        io.github.yanney.cobblemonskyblock.world.CatchSafety.register();
        io.github.yanney.cobblemonskyblock.world.SquatterRemoval.register();
        SpawnBalance.register();
        RareDrops.register();
        DropsToPlayer.register();
        TemplePlacer.register();
        OneBlockCommand.register();
        SpacePortal.register();
        Meteorite.register();
        io.github.yanney.cobblemonskyblock.boss.HeatranLair.register();
        io.github.yanney.cobblemonskyblock.boss.RayquazaBoss.register();
        Hud.register();

        PlayerSaves.register();
        LOGGER.info("Cobblemon One Block chargé.");
    }
}

package io.github.yanney.cobblemonskyblock.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Réglages du mod, lus dans {@code config/cobblemonskyblock.json}.
 *
 * <p>Le fichier est créé avec les valeurs par défaut au premier lancement. Toutes les valeurs
 * qui changent l'équilibre de la partie sont ici, pour pouvoir les ajuster sans recompiler
 * (règle du projet : pas de valeur magique cachée dans le code).</p>
 */
public final class SkyblockConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cobblemonskyblock.json");

    private static SkyblockConfig instance = new SkyblockConfig();

    /** Hauteur (Y) du bloc d'herbe de départ dans le monde normal. */
    public int startY = 64;

    /** Bloc posé au départ (le « one block »). */
    public String startBlock = "minecraft:grass_block";

    /** Bloc posé à côté du portail à la première arrivée dans le Nether (retour à un seul bloc). */
    public String netherArrivalBlock = "minecraft:netherrack";

    /**
     * Kit donné une seule fois à chaque joueur, au format {@code "identifiant quantité"}.
     * Le starter n'est pas ici : c'est l'écran de choix du starter de Cobblemon qui s'en charge.
     */
    public List<String> starterKit = new ArrayList<>(List.of("cobblemon:poke_ball 10"));

    /**
     * Tous les Pokémon de la dimension peuvent apparaître sur l'île, quel que soit le biome réel
     * (voir {@code AnyBiomeSpawning}). Mettre à {@code false} pour revenir aux biomes réels.
     */
    public boolean anyBiomeSpawning = true;

    /**
     * Durée (en ticks, 20 = 1 seconde) pendant laquelle une même case garde le même biome tiré au hasard.
     * 1200 = une minute : assez long pour qu'une tentative d'apparition soit cohérente, assez court pour varier.
     */
    public int biomeShuffleTicks = 1200;

    /** Espèces qui remplissent un seau de lave (identifiant Cobblemon, sans « cobblemon: »). */
    public List<String> lavaPokemon = new ArrayList<>(List.of("slugma", "magcargo"));

    /** Temps de recharge, en secondes, avant qu'un même Pokémon redonne de la lave. */
    public int lavaCooldownSeconds = 300;

    /** @return la configuration chargée */
    public static SkyblockConfig get() {
        return instance;
    }

    /** Charge le fichier de config, ou le crée avec les valeurs par défaut s'il n'existe pas. */
    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                SkyblockConfig loaded = GSON.fromJson(reader, SkyblockConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (IOException | RuntimeException e) {
                // Un fichier mal écrit à la main ne doit pas empêcher le jeu de démarrer.
                CobblemonSkyblock.LOGGER.error("Config illisible, valeurs par défaut utilisées : {}", FILE, e);
            }
        }
        save();
    }

    /** Réécrit le fichier (ajoute aussi les nouveaux réglages apparus dans une mise à jour du mod). */
    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            CobblemonSkyblock.LOGGER.error("Impossible d'écrire la config {}", FILE, e);
        }
    }
}

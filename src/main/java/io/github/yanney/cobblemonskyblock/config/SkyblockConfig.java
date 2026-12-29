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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * 200 = 10 secondes : assez long pour qu'une tentative d'apparition soit cohérente, assez court pour varier.
     */
    public int biomeShuffleTicks = 200;

    /** Pokémon clés pour progresser : leurs apparitions sont multipliées. */
    public List<String> keyPokemon = new ArrayList<>(List.of(
            "slugma", "magcargo", "geodude", "drilbur", "nosepass", "aron",
            "bronzor", "magnemite", "honedge", "durant", "ferroseed"));

    /** Multiplicateur du poids d'apparition des Pokémon clés (validé par Yann : x2). */
    public float keyPokemonWeightMultiplier = 2.0F;

    /** Niveau maximum des Pokémon sauvages par dimension (0 ou absent = pas de plafond). */
    public Map<String, Integer> levelCaps = new LinkedHashMap<>(Map.of(
            "minecraft:overworld", 25,
            "minecraft:the_nether", 45));

    /** Fichier .nbt du temple, dans config/cobblemonskyblock/ (non fourni : map non redistribuable). */
    public String templeFile = "temple.nbt";

    /** Distance (en blocs) entre l'île de départ et le centre du temple. */
    public int templeDistance = 1500;

    /** Hauteur du centre du temple. */
    public int templeY = 120;

    /** Le temple commence à se construire quand un joueur est à moins de cette distance. */
    public int templeTriggerRadius = 320;

    /** Blocs du temple posés toutes les 2 ticks (plus bas = plus doux pour les petits PC). */
    public int templeBlocksPerTick = 8000;

    /** Pokémon de l'espace qui défendent le portail (et qui pourront peupler l'Espace). */
    public List<String> spacePokemon = new ArrayList<>(List.of(
            "clefairy", "clefable", "lunatone", "solrock", "elgyem", "beheeyem",
            "bronzor", "bronzong", "staryu", "starmie", "beldum", "metang", "sigilyph"));

    /** Nombre de Pokémon dans la vague de défense du portail. */
    public int portalDefenders = 6;

    /** Niveaux des défenseurs du portail. */
    public int portalDefenderMinLevel = 45;
    public int portalDefenderMaxLevel = 55;

    /** Hauteur de la plateforme d'arrivée dans l'Espace. */
    public int spacePlatformY = 100;

    /** Distance minimale (blocs) entre le joueur et une apparition dans un monde One Block. Cobblemon met 16 : rien n'apparaîtrait sur une petite île. */
    public float minimumSpawnDistance = 0F;

    /**
     * Distance maximale (blocs) entre le joueur et la zone où Cobblemon tente une apparition, dans un monde One Block.
     * Cobblemon met 64 : la zone tombe presque toujours dans le vide, loin de l'île (mesuré : 0,1 apparition par minute).
     */
    public float maximumSpawnDistance = 10F;

    /** Pas de Phantoms dans un monde One Block (gamerule doInsomnia à false) : choix de Yann, 21/12. */
    public boolean disablePhantoms = true;

    /**
     * Un Pokémon sauvage qui reste ce nombre de secondes collé au joueur, sans combat ni capture,
     * disparaît (sur 1 bloc, il bloquait toutes les apparitions : 1 h 20 perdue en test). 0 = désactivé.
     * Choix de Yann, 21/12.
     */
    public int squatterDespawnSeconds = 180;

    /** Position et taille de la météorite de Deoxys dans l'Espace (loin de la plateforme d'arrivée). */
    public int meteoriteX = 0;
    public int meteoriteY = 110;
    /** À moins de 256 blocs de la plateforme : au-delà, le faisceau de balise n'est plus dessiné par le jeu. */
    public int meteoriteZ = 110;
    public int meteoriteRadius = 22;
    /** Rayon de la grotte intérieure, où se fait le combat contre Deoxys. */
    public int meteoriteHallRadius = 12;

    /** Deoxys qui sort de la météorite (propriétés Cobblemon). */
    public String deoxysProperties = "deoxys level=80";

    /**
     * Boss du Nether : quand un joueur est dans le Nether avec {@link #heatranEnderEyes} yeux de l'Ender sur lui
     * (tout pour ouvrir le portail de l'Espace), un bassin de lave se creuse, bouillonne, et Heatran en sort.
     * Propriétés Cobblemon du boss :
     */
    public String heatranProperties = "heatran level=50";
    /** Durée du bouillonnement avant l'apparition (ticks, 20 = 1 seconde). */
    public int heatranEmergeTicks = 100;
    /** Nombre d'yeux de l'Ender à avoir sur soi dans le Nether pour réveiller Heatran. */
    public int heatranEnderEyes = 12;

    /** Rayquaza : descend du ciel peu après la première arrivée dans l'Espace. */
    public String rayquazaProperties = "rayquaza level=80";
    /** Délai entre l'arrivée dans l'Espace et l'apparition de Rayquaza (ticks). */
    public int rayquazaDelayTicks = 200;
    /** Délai après le début du combat avant la Méga-Évolution (ticks). Nécessite Mega Showdown. */
    /** Inutilisé depuis la v0.1 : Rayquaza méga-évolue à sa première attaque (choix « mega » envoyé à Showdown). */
    public int rayquazaMegaDelayTicks = 60;

    /** Chance (en %) qu'un Magicarpe vaincu lâche le modèle de la Poké Canne. */
    public float magikarpRodTemplateChance = 5.0F;

    /**
     * Noigrumes rouges lâchés à chaque fois par Voltorbe de Hisui (Cobblemon : 0 ou 1), pour fabriquer des Poké Balls.
     * Maximum à 0 : drops normaux de Cobblemon. Demandé par Yann, 29/12.
     */
    public int hisuianVoltorbApricornMin = 2;
    public int hisuianVoltorbApricornMax = 4;

    /** Ce que lâche un Pokémon vaincu va droit dans l'inventaire du joueur (monde One Block). Demandé par Yann, 29/12. */
    public boolean pokemonDropsToInventory = true;


    /** @return la configuration chargée */
    /** Cache l'écran « Paramètres expérimentaux » (normal pour un monde moddé, inutile pour la vidéo). */
    public boolean hideExperimentalWarning = true;

    /** Version du fichier, pour corriger les anciennes valeurs par défaut lors d'une mise à jour. */
    public int configVersion = 0;
    private static final int CURRENT_VERSION = 4;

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
        migrate(instance);
        save();
    }

    private static void migrate(SkyblockConfig config) {
        if (config.configVersion < 2 && config.meteoriteZ == 450) {
            config.meteoriteZ = 180; // v2 : faisceau invisible au-delà de 256 blocs
        }
        if (config.configVersion < 3 && (config.meteoriteZ == 180 || config.meteoriteZ == 450)) {
            config.meteoriteZ = 110; // v3 : faisceau trop fin à 180 blocs, invisible depuis la plateforme
        }
        if (config.configVersion < 4 && config.meteoriteRadius == 11) {
            config.meteoriteRadius = 22; // v4 : météorite trop petite pour le combat, grotte intérieure
        }
        config.configVersion = CURRENT_VERSION;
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

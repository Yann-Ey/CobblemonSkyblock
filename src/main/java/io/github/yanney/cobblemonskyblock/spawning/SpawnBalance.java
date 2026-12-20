package io.github.yanney.cobblemonskyblock.spawning;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import kotlin.Unit;
import net.minecraft.server.level.ServerLevel;

/**
 * Équilibrage des apparitions dans un monde One Block :
 * <ul>
 *   <li>les Pokémon clés (lave, gravier, terre, fer…) apparaissent plus souvent ({@code keyPokemonWeightMultiplier}) ;</li>
 *   <li>le niveau des Pokémon sauvages est plafonné selon l'étape (dimension) où ils apparaissent.</li>
 * </ul>
 */
public final class SpawnBalance {
    private SpawnBalance() {}

    public static void register() {
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(Priority.NORMAL, event -> {
            if (event.getEntity() instanceof PokemonEntity entity
                    && entity.level() instanceof ServerLevel level
                    && isOneBlock(level)) {
                capLevel(level, entity.getPokemon());
            }
            return Unit.INSTANCE;
        });
    }

    /** Vrai si la dimension utilise le générateur vide du mod. */
    public static boolean isOneBlock(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof VoidChunkGenerator;
    }

    /** Poids modifié d'une apparition (appelé par le mixin de {@code SpawnablePosition}). */
    public static float adjustWeight(ServerLevel level, SpawnDetail detail, float weight) {
        if (!(detail instanceof PokemonSpawnDetail pokemonDetail) || !isOneBlock(level)) {
            return weight;
        }
        String species = pokemonDetail.getPokemon().getSpecies();
        if (species == null) {
            return weight;
        }
        String path = species.contains(":") ? species.substring(species.indexOf(':') + 1) : species;
        SkyblockConfig config = SkyblockConfig.get();
        return config.keyPokemon.contains(path.toLowerCase(java.util.Locale.ROOT)) ? weight * config.keyPokemonWeightMultiplier : weight;
    }

    private static void capLevel(ServerLevel level, Pokemon pokemon) {
        SkyblockConfig config = SkyblockConfig.get();
        String dimension = level.dimension().location().toString();
        Integer cap = config.levelCaps.get(dimension);
        if (cap == null || cap <= 0 || pokemon.getLevel() <= cap) {
            return;
        }
        // Un peu de variété sous le plafond, pour ne pas avoir que des niveaux identiques.
        int min = Math.max(1, cap - 4);
        pokemon.setLevel(min + io.github.yanney.cobblemonskyblock.debug.ModRandom.get(level).nextInt(cap - min + 1));
        // Les attaques avaient été tirées pour l'ancien niveau : on les refait pour le nouveau.
        pokemon.initializeMoveset(true);
    }
}

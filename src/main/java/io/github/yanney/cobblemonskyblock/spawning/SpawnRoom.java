package io.github.yanney.cobblemonskyblock.spawning;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Qui empêche les apparitions autour de lui dans un monde One Block.
 *
 * <p>Cobblemon ne fait rien apparaître à moins de {@code minimumDistanceBetweenEntities} (8 blocs) d'un être
 * vivant autre que le joueur visé. Sur une petite île, un ami ou un Pokémon sorti de sa Ball bloquait donc
 * toutes les apparitions. Ici, seuls les autres êtres vivants comptent encore (Pokémon sauvages, animaux…).</p>
 */
public final class SpawnRoom {

    private SpawnRoom() {
    }

    /** Retire les joueurs et leurs Pokémon de la liste de Cobblemon ; un monde normal garde sa liste. */
    public static List<Entity> blocking(ServerLevel level, List<Entity> nearby) {
        if (!(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return nearby;
        }
        return withoutTeams(nearby);
    }

    /** Tout sauf les joueurs et les Pokémon qui leur appartiennent. */
    public static List<Entity> withoutTeams(List<Entity> nearby) {
        return nearby.stream().filter(entity -> !(entity instanceof Player)
                && !(entity instanceof PokemonEntity pokemon && pokemon.getPokemon().isPlayerOwned())).toList();
    }
}

package io.github.yanney.cobblemonskyblock.world;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * « Un Pokémon sauvage ne squatte pas le bloc. »
 *
 * <p>Sur une île d'un bloc, un Pokémon sauvage posé sur la case du joueur empêche presque toutes les
 * autres apparitions (Cobblemon garde 8 blocs entre deux Pokémon). Mesuré : un Limagma est resté
 * 83 min, 2 apparitions seulement pendant ce temps. Dans un monde One Block, un Pokémon sauvage qui
 * reste collé au joueur trop longtemps, sans combat ni capture en cours, disparaît.</p>
 */
public final class SquatterRemoval {

    /** Distance horizontale au joueur en dessous de laquelle le Pokémon « squatte ». */
    private static final double RADIUS = 1.5;
    private static final int CHECK_EVERY = 20;

    /** Pokémon collé à un joueur → tick de début. */
    private static final Map<UUID, Long> SINCE = new HashMap<>();

    private SquatterRemoval() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(SquatterRemoval::tick);
    }

    private static void tick(MinecraftServer server) {
        int seconds = SkyblockConfig.get().squatterDespawnSeconds;
        long now = server.overworld().getGameTime();
        if (seconds <= 0 || now % CHECK_EVERY != 0) {
            return;
        }
        Set<UUID> seen = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            if (!(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
                continue;
            }
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator()) {
                    continue;
                }
                for (PokemonEntity pokemon : level.getEntitiesOfClass(PokemonEntity.class,
                        player.getBoundingBox().inflate(RADIUS, 2, RADIUS),
                        p -> isSquatter(p, player))) {
                    UUID id = pokemon.getUUID();
                    if (!seen.add(id)) {
                        continue;
                    }
                    long since = SINCE.computeIfAbsent(id, k -> now);
                    if (now - since >= seconds * 20L) {
                        level.sendParticles(ParticleTypes.POOF, pokemon.getX(), pokemon.getY() + 0.5,
                                pokemon.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
                        CobblemonSkyblock.LOGGER.info("Pokémon sauvage {} resté sur le joueur {} : retiré.",
                                pokemon.getPokemon().getSpecies().getName(), player.getGameProfile().getName());
                        pokemon.discard();
                        SINCE.remove(id);
                    }
                }
            }
        }
        // Parti, capturé, en combat : le compteur repart de zéro.
        SINCE.keySet().retainAll(seen);
    }

    private static boolean isSquatter(PokemonEntity pokemon, ServerPlayer player) {
        if (!pokemon.isAlive() || !pokemon.getPokemon().isWild() || pokemon.isPersistenceRequired()
                || pokemon.isBusy() || pokemon.isBattling() || pokemon.isVehicle() || pokemon.isPassenger()) {
            return false;
        }
        double dx = pokemon.getX() - player.getX();
        double dz = pokemon.getZ() - player.getZ();
        return dx * dx + dz * dz <= RADIUS * RADIUS;
    }
}

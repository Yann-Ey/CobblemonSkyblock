package io.github.yanney.cobblemonskyblock.world;

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * « Une capture ne tombe pas dans le vide. »
 *
 * <p>Quand une Poké Ball touche un Pokémon, Cobblemon la fait rebondir un peu en arrière, puis
 * tomber jusqu'au sol avant de trembler. Sur une petite île, elle rebondit hors du bloc et tombe
 * dans le vide : la capture est perdue (mesuré en jeu le 21/12, sur le bloc de départ).</p>
 *
 * <p>Dans un monde One Block, une Ball en train de capturer reste en l'air là où elle a touché le
 * Pokémon (plus de rebond ni de chute) : Cobblemon lance alors les secousses sur place.</p>
 */
public final class CatchSafety {

    /** Pokémon en cours de capture → là où il était quand la Ball l'a touché, et depuis quand. */
    private static final Map<PokemonEntity, Pending> PENDING = new HashMap<>();

    /** Au-delà, on oublie (capture finie depuis longtemps). */
    private static final long MAX_TICKS = 20 * 30;

    private record Pending(EmptyPokeBallEntity ball, Vec3 position, long since) {
    }

    private CatchSafety() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CatchSafety::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (!(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
                continue;
            }
            for (EmptyPokeBallEntity ball : level.getEntities(EntityTypeTest.forClass(EmptyPokeBallEntity.class),
                    b -> b.getCaptureState() == EmptyPokeBallEntity.CaptureState.HIT
                            || b.getCaptureState() == EmptyPokeBallEntity.CaptureState.FALL)) {
                // On ne la laisse jamais rebondir ni tomber : même au-dessus du bloc, elle glissait
                // au bord en tombant (mesuré : 2 captures perdues sur 3 en ne testant que le sol).
                if (ball.isNoGravity() && ball.getDeltaMovement().lengthSqr() < 1.0E-6) {
                    continue;
                }
                PokemonEntity target = ball.getCapturingPokemon();
                if (target != null && !PENDING.containsKey(target)) {
                    PENDING.put(target, new Pending(ball, target.position(), level.getGameTime()));
                }
                // Plus de rebond ni de chute : la Ball reste au-dessus de l'île.
                ball.setDeltaMovement(Vec3.ZERO);
                ball.setNoGravity(true);
            }
        }
        bringBackFreed(server);
    }

    /**
     * Un Pokémon qui se libère réapparaissait à ~2 blocs, au-dessus du vide (mesuré : 3 fois sur 4).
     * On le remet là où la Ball l'avait touché.
     */
    private static void bringBackFreed(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<PokemonEntity, Pending>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<PokemonEntity, Pending> entry = it.next();
            PokemonEntity pokemon = entry.getKey();
            Pending pending = entry.getValue();
            if (pokemon.isRemoved() || now - pending.since() > MAX_TICKS) {
                it.remove();
                continue;
            }
            EmptyPokeBallEntity ball = pending.ball();
            boolean freed = ball.isRemoved()
                    || ball.getCaptureState() == EmptyPokeBallEntity.CaptureState.BROKEN_FREE;
            if (!freed || pokemon.isInvisible() || !pokemon.getPokemon().isWild()) {
                continue;
            }
            if (pokemon.position().distanceToSqr(pending.position()) > 0.25) {
                pokemon.teleportTo(pending.position().x, pending.position().y, pending.position().z);
                pokemon.setDeltaMovement(Vec3.ZERO);
            }
            it.remove();
        }
    }
}

package io.github.yanney.cobblemonskyblock.world;

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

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
                // Plus de rebond ni de chute : la Ball reste au-dessus de l'île.
                ball.setDeltaMovement(Vec3.ZERO);
                ball.setNoGravity(true);
            }
        }
    }
}

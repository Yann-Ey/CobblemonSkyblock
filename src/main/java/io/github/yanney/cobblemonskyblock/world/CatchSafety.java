package io.github.yanney.cobblemonskyblock.world;

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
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
 * <p>Dans un monde One Block, une Ball en train de capturer qui n'a pas de sol juste sous elle
 * reste en l'air là où elle est : Cobblemon lance alors les secousses sur place.</p>
 */
public final class CatchSafety {

    /** Hauteur sous la Ball où l'on cherche un sol avant de la retenir. */
    private static final int GROUND_SEARCH = 3;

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
                if (ball.isNoGravity() || hasGroundBelow(level, ball.blockPosition())) {
                    continue;
                }
                // Plus de rebond ni de chute : la Ball reste au-dessus de l'île.
                ball.setDeltaMovement(Vec3.ZERO);
                ball.setNoGravity(true);
            }
        }
    }

    static boolean hasGroundBelow(ServerLevel level, BlockPos pos) {
        for (int dy = 1; dy <= GROUND_SEARCH; dy++) {
            BlockPos below = pos.below(dy);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}

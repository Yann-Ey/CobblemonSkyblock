package io.github.yanney.cobblemonskyblock.world;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * « Le premier arbre ne tue pas le joueur. »
 *
 * <p>Sur un seul bloc, la première pousse est plantée là où le joueur se tient. Quand l'arbre
 * pousse, le tronc apparaît dans le joueur, et Minecraft le pousse vers la case libre la plus
 * proche : sur le côté, donc dans le vide (mesuré en jeu le 21/12).</p>
 *
 * <p>Dans un monde One Block, si un joueur se retrouve coincé dans un bloc plein, on le pose
 * au-dessus, sur le premier endroit où il tient debout (en haut de l'arbre). Rien d'autre ne
 * change : une chute normale reste mortelle.</p>
 */
public final class StuckRescue {

    /** Hauteur maximale où l'on cherche une place libre au-dessus du joueur. */
    private static final int MAX_RISE = 24;

    private StuckRescue() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(StuckRescue::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || player.isCreative() && player.getAbilities().flying) {
                continue;
            }
            ServerLevel level = player.serverLevel();
            if (!(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
                continue;
            }
            // isInWall teste toute la boîte autour des yeux, comme la suffocation de Minecraft :
            // le joueur peut avoir les pieds dans l'air et la moitié du corps dans le tronc.
            if (!player.isInWall()) {
                continue;
            }
            BlockPos feet = player.blockPosition();
            // D'abord une place libre à côté, sur l'île (même hauteur ou un peu plus haut) ;
            // sinon, au-dessus (en haut de l'arbre quand l'île n'a qu'un bloc).
            BlockPos free = findNearbySpot(level, feet);
            // On cherche au-dessus de chaque bloc touché par le joueur (son bloc, puis le tronc à côté).
            AABB box = player.getBoundingBox().deflate(1.0E-3);
            for (BlockPos column : free != null ? java.util.List.<BlockPos>of() : BlockPos.betweenClosed(
                    Mth.floor(box.minX), feet.getY(), Mth.floor(box.minZ),
                    Mth.floor(box.maxX), feet.getY(), Mth.floor(box.maxZ))) {
                free = findStandingSpot(level, column.immutable());
                if (free != null) {
                    break;
                }
            }
            if (free != null) {
                player.teleportTo(free.getX() + 0.5, free.getY(), free.getZ() + 0.5);
                player.setDeltaMovement(0, 0, 0);
                CobblemonSkyblock.LOGGER.info("Joueur {} coincé en {} : remonté en {}", player.getName().getString(), feet, free);
            }
        }
    }

    /** Rayon horizontal où l'on cherche une place sur l'île avant de remonter. */
    private static final int NEARBY_RADIUS = 3;

    /** Place libre la plus proche autour du joueur, sur un sol, à sa hauteur ou jusqu'à 2 blocs plus haut. */
    static BlockPos findNearbySpot(ServerLevel level, BlockPos feet) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -NEARBY_RADIUS; dx <= NEARBY_RADIUS; dx++) {
                for (int dz = -NEARBY_RADIUS; dz <= NEARBY_RADIUS; dz++) {
                    BlockPos pos = feet.offset(dx, dy, dz);
                    if (!standable(level, pos)) {
                        continue;
                    }
                    double dist = dx * dx + dz * dz + dy * dy * 4.0;
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = pos;
                    }
                }
            }
        }
        return best;
    }

    /** Pieds et tête libres, sol solide dessous (pas de feuilles : on ne veut pas poser le joueur sur la canopée). */
    static boolean standable(ServerLevel level, BlockPos pos) {
        var below = level.getBlockState(pos.below());
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && !below.getCollisionShape(level, pos.below()).isEmpty()
                && !below.is(net.minecraft.tags.BlockTags.LEAVES);
    }

    /** Première case au-dessus où les pieds et la tête sont libres et où il y a un sol. */
    static BlockPos findStandingSpot(ServerLevel level, BlockPos feet) {
        for (int dy = 1; dy <= MAX_RISE; dy++) {
            BlockPos pos = feet.above(dy);
            boolean free = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
            boolean ground = !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
            if (free && ground) {
                return pos;
            }
        }
        return null;
    }
}

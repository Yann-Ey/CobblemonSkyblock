package io.github.yanney.cobblemonskyblock.world;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Show;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * « Retour à un seul bloc » à la première arrivée dans le Nether.
 *
 * <p>Le Nether est vide lui aussi. Quand le joueur y entre, Minecraft crée le portail de retour
 * (avec son cadre d'obsidienne). On ajoute <b>un seul</b> bloc de netherrack collé au portail :
 * c'est sur ce bloc que les Pokémon du Nether pourront apparaître, et c'est au joueur d'agrandir.</p>
 *
 * <p>Le bloc n'est posé qu'une fois par joueur (tag {@link #ARRIVAL_TAG}).</p>
 */
public final class NetherArrival {

    private static final String ARRIVAL_TAG = CobblemonSkyblock.MOD_ID + ".nether_atteint";

    private NetherArrival() {
    }

    /** Branche l'événement de changement de dimension. */
    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(NetherArrival::onChangeWorld);
    }

    private static void onChangeWorld(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        if (destination.dimension() != Level.NETHER
                || !(destination.getChunkSource().getGenerator() instanceof VoidChunkGenerator)
                || player.getTags().contains(ARRIVAL_TAG)) {
            return;
        }
        BlockPos feet = player.blockPosition();
        // Arrivée sans portail sous les pieds (téléportation, commande, portail d'un autre mod) :
        // on pose le bloc SOUS le joueur, sinon il tombe dans le vide dès son arrivée.
        BlockPos target = hasGroundBelow(destination, feet) ? findSpotNextTo(destination, feet) : feet.below();
        destination.setBlockAndUpdate(target,
                StartingIsland.resolveBlock(SkyblockConfig.get().netherArrivalBlock, Blocks.NETHERRACK).defaultBlockState());
        player.addTag(ARRIVAL_TAG);
        Show.sign(player, "nether");
        CobblemonSkyblock.LOGGER.info("Bloc d'arrivée du Nether posé en {} pour {}", target, player.getName().getString());
    }

    /** Vrai s'il y a un bloc solide juste sous le joueur (le bas du cadre du portail, normalement). */
    static boolean hasGroundBelow(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    /**
     * Cherche une case vide au niveau du sol du portail, sur un des 4 côtés du joueur,
     * pour que le bloc de netherrack prolonge le cadre du portail.
     */
    private static BlockPos findSpotNextTo(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            // On s'éloigne de 2 cases pour sortir du cadre du portail (épais d'un bloc).
            BlockPos candidate = floor.relative(direction, 2);
            if (level.getBlockState(candidate).isAir()) {
                return candidate;
            }
        }
        return floor.relative(Direction.NORTH, 3);
    }
}

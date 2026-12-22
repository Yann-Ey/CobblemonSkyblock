package io.github.yanney.cobblemonskyblock.debug;

import com.cobblemon.mod.common.Cobblemon;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.spawning.SpawnBalance;
import io.github.yanney.cobblemonskyblock.temple.TemplePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /oneblock preflight} : la liste de vérifications à lancer juste avant d'appuyer sur « enregistrer ».
 * Chaque ligne est verte (✔) ou rouge (✘) ; une seule ligne rouge = ne pas tourner.
 */
public final class Preflight {
    private static final ResourceLocation STANDARD_SKYBLOCK_ISLAND =
            ResourceLocation.fromNamespaceAndPath("skyvoid_standard_skyblock", "place_island");

    private Preflight() {}

    public record Check(boolean ok, Component label) {}

    public static List<Check> run(MinecraftServer server) {
        List<Check> checks = new ArrayList<>();
        ServerLevel overworld = server.overworld();
        SkyblockConfig config = SkyblockConfig.get();
        boolean oneBlock = SpawnBalance.isOneBlock(overworld);
        checks.add(new Check(oneBlock, Component.translatable("preflight.cobblemonskyblock.world")));
        if (!oneBlock) {
            return checks;
        }
        BlockPos start = new BlockPos(0, config.startY, 0);
        checks.add(new Check(!overworld.getBlockState(start).isAir(), Component.translatable("preflight.cobblemonskyblock.start_block")));
        // Le mod Standard Skyblock pose son île par-dessus le bloc de départ dans chaque monde neuf.
        checks.add(new Check(server.getFunctions().get(STANDARD_SKYBLOCK_ISLAND).isEmpty(),
                Component.translatable("preflight.cobblemonskyblock.no_other_island")));
        checks.add(new Check(TemplePlacer.templeFileExists(), Component.translatable("preflight.cobblemonskyblock.temple_file")));
        checks.add(new Check(TemplePlacer.isDone(overworld), Component.translatable("preflight.cobblemonskyblock.temple_built")));
        checks.add(new Check(SpacePortal.hasPortal(overworld), Component.translatable("preflight.cobblemonskyblock.portal")));
        float distance = Cobblemon.INSTANCE.getConfig().getMinimumSpawningZoneDistanceFromPlayer();
        checks.add(new Check(distance <= config.minimumSpawnDistance,
                Component.translatable("preflight.cobblemonskyblock.spawn_distance", String.valueOf(distance))));
        if (config.disablePhantoms) {
            checks.add(new Check(!server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOINSOMNIA),
                    Component.translatable("preflight.cobblemonskyblock.no_phantoms")));
        }
        float maxDistance = Cobblemon.INSTANCE.getConfig().getMaximumSpawningZoneDistanceFromPlayer();
        checks.add(new Check(maxDistance <= Math.max(config.maximumSpawnDistance, config.minimumSpawnDistance + 1F),
                Component.translatable("preflight.cobblemonskyblock.spawn_max_distance", String.valueOf(maxDistance))));
        ServerLevel space = server.getLevel(SpacePortal.SPACE);
        checks.add(new Check(space != null, Component.translatable("preflight.cobblemonskyblock.space")));
        if (space != null) {
            // La météorite se crée au premier passage ; si elle existe déjà, c'est qu'on a testé dans ce monde.
            checks.add(new Check(!Meteorite.isGenerated(space), Component.translatable("preflight.cobblemonskyblock.fresh_space")));
        }
        checks.add(new Check(ModRandom.seed() == null, Component.translatable("preflight.cobblemonskyblock.no_seed")));
        return checks;
    }
}

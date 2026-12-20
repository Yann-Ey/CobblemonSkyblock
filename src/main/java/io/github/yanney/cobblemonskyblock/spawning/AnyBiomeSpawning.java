package io.github.yanney.cobblemonskyblock.spawning;

import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * « Tous les Pokémon peuvent apparaître sur l'île, où qu'elle soit. »
 *
 * <p>Problème : Cobblemon choisit les Pokémon selon le biome. Sur une île au milieu du vide,
 * le joueur serait bloqué si son île tombait dans un biome pauvre.</p>
 *
 * <p>Solution : à chaque tentative d'apparition de Cobblemon, on lui fait croire que la case
 * visée est dans un biome tiré au hasard parmi tous ceux de la dimension (Overworld ou Nether).
 * Le reste des règles de Cobblemon s'applique normalement (eau pour les Pokémon Eau, nuit,
 * bloc sous les pieds…) : seul le biome est remplacé. Le vrai biome du monde ne change pas
 * (couleurs, météo et sons restent normaux).</p>
 *
 * <p>Le tirage est <b>stable</b> pour une même case pendant une courte durée
 * ({@link SkyblockConfig#biomeShuffleTicks}) : Cobblemon interroge le biome plusieurs fois
 * pendant une même tentative, il doit obtenir la même réponse à chaque fois.</p>
 */
public final class AnyBiomeSpawning {

    private AnyBiomeSpawning() {
    }

    /**
     * Donne le biome « vu par Cobblemon » pour une tentative d'apparition.
     *
     * @param level    monde de la tentative
     * @param position case visée
     * @return un biome tiré au hasard, ou {@code null} pour laisser Cobblemon utiliser le vrai biome
     *         (monde normal, dimension Espace, réglage désactivé…)
     */
    @Nullable
    public static Holder<Biome> pick(ServerLevel level, BlockPos position) {
        SkyblockConfig config = SkyblockConfig.get();
        if (!config.anyBiomeSpawning || !(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return null;
        }
        TagKey<Biome> pool;
        if (level.dimension() == Level.OVERWORLD) {
            pool = BiomeTags.IS_OVERWORLD;
        } else if (level.dimension() == Level.NETHER) {
            pool = BiomeTags.IS_NETHER;
        } else {
            // Espace et autres dimensions : le vrai biome (l'Espace a ses propres Pokémon).
            return null;
        }

        Registry<Biome> registry = level.registryAccess().registryOrThrow(Registries.BIOME);
        Optional<HolderSet.Named<Biome>> tag = registry.getTag(pool);
        if (tag.isEmpty() || tag.get().size() == 0) {
            return null;
        }
        List<Holder<Biome>> biomes = tag.get().stream().toList();

        // Graine stable : même case (par cubes de 4 blocs, comme les biomes de Minecraft),
        // même tranche de temps, même monde => même biome.
        long timeSlice = level.getGameTime() / Math.max(1, config.biomeShuffleTicks);
        long seed = level.getSeed()
                ^ (position.getX() >> 2) * 341873128712L
                ^ (position.getY() >> 2) * 132897987541L
                ^ (position.getZ() >> 2) * 42317861L
                ^ timeSlice * 0x9E3779B97F4A7C15L;
        int index = (int) Math.floorMod(mix(seed), (long) biomes.size());
        return biomes.get(index);
    }

    /** Mélange les bits d'une graine (SplitMix64) pour un tirage bien réparti. */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

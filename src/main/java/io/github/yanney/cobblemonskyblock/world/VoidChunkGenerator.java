package io.github.yanney.cobblemonskyblock.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Générateur de monde entièrement vide, mais qui garde de vrais biomes.
 *
 * <p>Pourquoi ne pas utiliser le monde « superflat vide » de Minecraft ? Parce qu'il n'a qu'un
 * seul biome. Or Cobblemon choisit les Pokémon qui apparaissent selon le biome : avec un seul
 * biome, le joueur verrait toujours les mêmes Pokémon. Ici, on garde la source de biomes normale
 * (celle de l'Overworld ou du Nether, donnée dans le JSON du monde) et on ne pose simplement
 * aucun bloc. Quand le joueur agrandit son île, les Pokémon changent selon l'endroit.</p>
 *
 * <p>Aucun bloc, aucune grotte, aucun minerai, aucun arbre et aucune structure (village, fort…)
 * n'est généré : tout ce que le joueur possède vient des Pokémon.</p>
 */
public class VoidChunkGenerator extends ChunkGenerator {

    /** Format JSON : {@code {"type": "cobblemonskyblock:void", "biome_source": {...}}}. */
    public static final MapCodec<VoidChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource)
    ).apply(instance, VoidChunkGenerator::new));

    /** Hauteur totale nominale (celle de l'Overworld) ; sans effet réel puisque rien n'est généré. */
    private static final int GEN_DEPTH = 384;

    /**
     * @param biomeSource source des biomes (Overworld, Nether ou biome fixe de l'Espace)
     */
    public VoidChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // Pas de grottes : il n'y a rien à creuser.
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random,
                             ChunkAccess chunk) {
        // Pas de surface (herbe, sable…) : le vide reste vide.
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        // Pas d'animaux posés à la génération : les seuls êtres vivants sont les Pokémon qui apparaissent sur l'île.
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        // Pas d'arbres, de fleurs ni de minerais : sinon des blocs flotteraient dans le vide.
    }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState,
                                 StructureManager structureManager, ChunkAccess chunk,
                                 StructureTemplateManager templateManager) {
        // Pas de structures vanilla : le seul « fort » de la partie est le temple grec, posé par le mod.
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        // Le chunk est déjà vide (rempli d'air) : on le rend tel quel.
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getSeaLevel() {
        // Sans eau générée, le niveau de la mer ne sert qu'à quelques règles d'apparition : on garde celui de l'Overworld.
        return 63;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        // Aucun sol : la « hauteur du terrain » est le bas du monde.
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
        return new NoiseColumn(height.getMinBuildHeight(), new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Cobblemon One Block : monde vide");
    }

    /**
     * Aucune structure dans un monde vide : on évite que Minecraft calcule les anneaux de forts
     * (les yeux de l'Ender visent le temple, voir EnderEyeItemMixin).
     */
    @Override
    public net.minecraft.world.level.chunk.ChunkGeneratorStructureState createState(
            net.minecraft.core.HolderLookup<net.minecraft.world.level.levelgen.structure.StructureSet> structureSets,
            net.minecraft.world.level.levelgen.RandomState randomState, long seed) {
        return net.minecraft.world.level.chunk.ChunkGeneratorStructureState.createForFlat(
                randomState, seed, biomeSource, java.util.stream.Stream.empty());
    }
}

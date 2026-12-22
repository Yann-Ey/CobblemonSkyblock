package io.github.yanney.cobblemonskyblock.temple;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Le temple vers l'Espace : une construction .nbt posée loin de l'île, flottante.
 *
 * <p>La map n'est pas redistribuable : elle n'est pas dans le jar. Le joueur la met lui-même dans
 * {@code config/cobblemonskyblock/temple.nbt}. Sans ce fichier, rien n'est posé (un avertissement est écrit).</p>
 *
 * <p>Optimisation : le temple (≈ 640 000 blocs) est posé <b>par petits paquets à chaque tick</b>, seulement
 * quand un joueur s'approche, trié chunk par chunk, sans mises à jour de voisins. Aucun gel du jeu.
 * L'avancement est sauvegardé avec le monde : si on quitte au milieu, ça reprend là où ça s'était arrêté.</p>
 */
public final class TemplePlacer {
    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_temple";
    /** Pas de mise à jour des voisins ni de drops : le plus rapide possible. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Blocs du temple triés par chunk : position relative compactée + index de palette. */
    private static long[] packedPositions;
    private static int[] paletteIndexes;
    private static BlockState[] palette;
    private static int sizeX, sizeY, sizeZ;
    private static boolean loadFailed;
    /** Mis à vrai par {@code /oneblock temple} : construit le temple tout de suite, sans attendre un joueur. */
    private static boolean forced;

    private TemplePlacer() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(TemplePlacer::chooseLocation);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            packedPositions = null;
            paletteIndexes = null;
            palette = null;
            loadFailed = false;
            forced = false;
        });
        ServerTickEvents.END_SERVER_TICK.register(TemplePlacer::tick);
    }

    /** Centre du temple (cible des yeux de l'Ender), ou {@code null} hors d'un monde One Block. */
    public static BlockPos center(ServerLevel level) {
        if (level != level.getServer().overworld() || !(level.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return null;
        }
        TempleState state = state(level);
        return state.hasOrigin ? state.center : null;
    }

    /**
     * Lance la construction immédiate du temple (pré-génération avant le tournage).
     *
     * @return un message pour le joueur
     */
    public static Component forceBuild(ServerLevel overworld) {
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return Component.translatable("command.cobblemonskyblock.not_one_block");
        }
        TempleState state = state(overworld);
        if (state.done) {
            return Component.translatable("command.cobblemonskyblock.temple_done", state.center.toShortString());
        }
        loadFailed = false;
        forced = true;
        return Component.translatable("command.cobblemonskyblock.temple_started", state.center.toShortString());
    }

    /** Le temple est-il entièrement posé ? (vérification avant tournage) */
    /**
     * Replace le portail dans une salle du temple déjà construit (mondes faits avant ce changement).
     * Sans bornes enregistrées, on cherche dans un cube de 160 blocs autour du centre.
     */
    public static BlockPos relocatePortal(ServerLevel overworld) {
        TempleState state = state(overworld);
        if (!state.done) {
            return null;
        }
        BlockPos min = state.min != null ? state.min : state.center.offset(-80, -60, -80);
        BlockPos max = state.max != null ? state.max : state.center.offset(80, 60, 80);
        return SpacePortal.buildInside(overworld, min, max, state.center);
    }

    public static boolean isDone(ServerLevel overworld) {
        return state(overworld).done;
    }

    /** Le fichier du temple (non redistribuable, gardé hors du dépôt) est-il présent ? */
    public static boolean templeFileExists() {
        return java.nio.file.Files.exists(templeFile());
    }

    private static Path templeFile() {
        return FabricLoader.getInstance().getConfigDir().resolve(CobblemonSkyblock.MOD_ID).resolve(SkyblockConfig.get().templeFile);
    }

    private static TempleState state(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TempleState.FACTORY, SAVE_NAME);
    }

    /** Au premier lancement : direction au hasard, à {@code templeDistance} blocs de l'île. */
    private static void chooseLocation(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return;
        }
        TempleState state = state(overworld);
        if (state.hasOrigin) {
            return;
        }
        SkyblockConfig config = SkyblockConfig.get();
        double angle = RandomSource.create(overworld.getSeed()).nextDouble() * Math.PI * 2;
        int x = (int) Math.round(Math.cos(angle) * config.templeDistance);
        int z = (int) Math.round(Math.sin(angle) * config.templeDistance);
        state.center = new BlockPos(x, config.templeY, z);
        state.hasOrigin = true;
        state.setDirty();
        CobblemonSkyblock.LOGGER.info("Temple prévu autour de {}", state.center);
    }

    private static void tick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (server.getTickCount() % 2 != 0 || !(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return;
        }
        TempleState state = state(overworld);
        if (!state.hasOrigin || state.done || loadFailed || !(forced || playerNear(overworld, state.center))) {
            return;
        }
        if (packedPositions == null && !load(overworld)) {
            return;
        }
        BlockPos origin = state.center.offset(-sizeX / 2, -sizeY / 2, -sizeZ / 2);
        // Pré-génération demandée : on va 4 fois plus vite (personne n'est encore en train de jouer).
        int budget = SkyblockConfig.get().templeBlocksPerTick * (forced ? 4 : 1);
        int end = Math.min(packedPositions.length, state.progress + budget);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = state.progress; i < end; i++) {
            long p = packedPositions[i];
            pos.set(origin.getX() + unpackX(p), origin.getY() + unpackY(p), origin.getZ() + unpackZ(p));
            overworld.setBlock(pos, palette[paletteIndexes[i]], FLAGS);
        }
        state.progress = end;
        if (end >= packedPositions.length) {
            state.done = true;
            forced = false;
            CobblemonSkyblock.LOGGER.info("Temple terminé ({} blocs)", packedPositions.length);
            // Le portail de l'Espace se pose dans la plus grande salle du temple (sinon au sommet).
            state.min = origin;
            state.max = origin.offset(sizeX - 1, sizeY - 1, sizeZ - 1);
            SpacePortal.buildInside(overworld, state.min, state.max, state.center);
            packedPositions = null;
            paletteIndexes = null;
            palette = null;
        }
        state.setDirty();
    }

    private static boolean playerNear(ServerLevel level, BlockPos center) {
        double radius = SkyblockConfig.get().templeTriggerRadius;
        double r2 = radius * radius;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - center.getX();
            double dz = player.getZ() - center.getZ();
            if (dx * dx + dz * dz <= r2) {
                return true;
            }
        }
        return false;
    }

    /** Lit le .nbt du temple et trie ses blocs chunk par chunk (l'air et le vide de structure sont ignorés). */
    private static boolean load(ServerLevel level) {
        Path file = templeFile();
        if (!Files.isRegularFile(file)) {
            CobblemonSkyblock.LOGGER.warn("Temple introuvable : mets le fichier .nbt dans {}", file);
            loadFailed = true;
            return false;
        }
        try {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            ListTag size = root.getList("size", Tag.TAG_INT);
            sizeX = size.getInt(0);
            sizeY = size.getInt(1);
            sizeZ = size.getInt(2);

            HolderGetter<Block> blocks = level.holderLookup(Registries.BLOCK);
            ListTag paletteTag = root.contains("palette") ? root.getList("palette", Tag.TAG_COMPOUND)
                    : root.getList("palettes", Tag.TAG_LIST).getList(0);
            palette = new BlockState[paletteTag.size()];
            for (int i = 0; i < palette.length; i++) {
                palette[i] = NbtUtils.readBlockState(blocks, paletteTag.getCompound(i));
            }

            ListTag blockList = root.getList("blocks", Tag.TAG_COMPOUND);
            long[] keys = new long[blockList.size()];
            int count = 0;
            for (int i = 0; i < blockList.size(); i++) {
                CompoundTag entry = blockList.getCompound(i);
                int stateIndex = entry.getInt("state");
                BlockState blockState = palette[stateIndex];
                if (blockState.isAir() || blockState.is(Blocks.STRUCTURE_VOID)) {
                    continue;
                }
                ListTag p = entry.getList("pos", Tag.TAG_INT);
                int x = p.getInt(0), y = p.getInt(1), z = p.getInt(2);
                // Clé de tri : chunk (X puis Z), puis Y montant : le temple se pose chunk après chunk, de bas en haut.
                long chunkKey = ((long) (x >> 4) << 8) | (z >> 4);
                keys[count++] = (chunkKey << 44) | ((long) y << 32) | ((long) x << 16) | z;
                stateIndexes(count - 1, stateIndex, blockList.size());
            }
            sortAndPack(keys, count);
            CobblemonSkyblock.LOGGER.info("Temple chargé : {} blocs, taille {}x{}x{}", count, sizeX, sizeY, sizeZ);
            return true;
        } catch (IOException | RuntimeException e) {
            CobblemonSkyblock.LOGGER.error("Impossible de lire le temple {}", file, e);
            loadFailed = true;
            return false;
        }
    }

    private static int[] rawStates;

    private static void stateIndexes(int i, int stateIndex, int capacity) {
        if (rawStates == null || rawStates.length < capacity) {
            rawStates = new int[capacity];
        }
        rawStates[i] = stateIndex;
    }

    /** Trie les blocs par clé (chunk puis hauteur) en gardant leur index de palette associé. */
    private static void sortAndPack(long[] keys, int count) {
        Integer[] order = new Integer[count];
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> Long.compare(keys[a], keys[b]));
        packedPositions = new long[count];
        paletteIndexes = new int[count];
        for (int i = 0; i < count; i++) {
            long k = keys[order[i]];
            int y = (int) ((k >> 32) & 0xFFF);
            int x = (int) ((k >> 16) & 0xFFFF);
            int z = (int) (k & 0xFFFF);
            packedPositions[i] = pack(x, y, z);
            paletteIndexes[i] = rawStates[order[i]];
        }
        rawStates = null;
    }

    private static long pack(int x, int y, int z) {
        return ((long) x << 40) | ((long) y << 20) | z;
    }

    private static int unpackX(long p) { return (int) (p >>> 40); }
    private static int unpackY(long p) { return (int) ((p >>> 20) & 0xFFFFF); }
    private static int unpackZ(long p) { return (int) (p & 0xFFFFF); }

    /** Sauvegardé avec le monde : où est le temple, et jusqu'où il a été posé. */
    static final class TempleState extends SavedData {
        static final SavedData.Factory<TempleState> FACTORY = new SavedData.Factory<>(TempleState::new, TempleState::load, null);

        boolean hasOrigin;
        BlockPos center = BlockPos.ZERO;
        int progress;
        boolean done;
        BlockPos min;
        BlockPos max;

        static TempleState load(CompoundTag tag, HolderLookup.Provider registries) {
            TempleState state = new TempleState();
            state.hasOrigin = tag.getBoolean("hasOrigin");
            state.center = BlockPos.of(tag.getLong("center"));
            state.progress = tag.getInt("progress");
            state.done = tag.getBoolean("done");
            if (tag.contains("min")) {
                state.min = BlockPos.of(tag.getLong("min"));
                state.max = BlockPos.of(tag.getLong("max"));
            }
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("hasOrigin", hasOrigin);
            tag.putLong("center", center.asLong());
            tag.putInt("progress", progress);
            tag.putBoolean("done", done);
            if (min != null) {
                tag.putLong("min", min.asLong());
                tag.putLong("max", max.asLong());
            }
            return tag;
        }
    }
}

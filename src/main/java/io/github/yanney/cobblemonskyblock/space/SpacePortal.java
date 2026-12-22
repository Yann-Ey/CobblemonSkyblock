package io.github.yanney.cobblemonskyblock.space;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Hud;
import io.github.yanney.cobblemonskyblock.display.Show;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Le portail de l'Espace, au sommet du temple.
 *
 * <ol>
 *   <li>12 cadres autour d'un trou de 3x3 (même forme qu'un portail de l'End).</li>
 *   <li>Le 12e œil de l'Ender lance la <b>défense</b> : une vague de Pokémon de l'espace apparaît autour.</li>
 *   <li>Quand ils sont tous vaincus ou capturés, la surface étoilée s'ouvre : y entrer mène à l'Espace.</li>
 * </ol>
 */
public final class SpacePortal {
    public static final ResourceKey<Level> SPACE = ResourceKey.create(Registries.DIMENSION, CobblemonSkyblock.id("espace"));
    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_portal";
    private static ServerBossEvent bossBar;

    private SpacePortal() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(SpacePortal::tick);
        ServerTickEvents.END_SERVER_TICK.register(SpacePortal::aura);
    }

    /**
     * Décor autour du portail, pour qu'il ne soit pas « tout seul dans le sol » : estrade de purpur bordée
     * d'obsidienne pleureuse, 4 colonnes coiffées de barres de l'End, grappes d'améthyste. Ne pose rien
     * là où il y a déjà un bloc (on ne casse pas le temple), sauf le sol de l'estrade.
     */
    static void decorate(ServerLevel level, BlockPos center) {
        BlockPos floor = center.below();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                if (ring <= 1) {
                    continue; // sous le trou du portail : on garde le sol du temple
                }
                BlockPos f = floor.offset(dx, 0, dz);
                if (level.getBlockState(f).isAir()) {
                    continue; // pas de sol à cet endroit (bord de salle) : on n'ajoute pas de plancher dans le vide
                }
                level.setBlock(f, (ring == 4 ? Blocks.CRYING_OBSIDIAN : Blocks.PURPUR_BLOCK).defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            BlockPos base = center.offset(c[0], 0, c[1]);
            if (!level.getBlockState(base).isAir() || !level.getBlockState(base.above(3)).isAir()) {
                continue;
            }
            level.setBlock(base, Blocks.PURPUR_PILLAR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.above(), Blocks.PURPUR_PILLAR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.above(2), Blocks.PURPUR_PILLAR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.above(3), Blocks.END_ROD.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int[] c : new int[][]{{-4, 0}, {4, 0}, {0, -4}, {0, 4}}) {
            BlockPos p = center.offset(c[0], 0, c[1]);
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.AMETHYST_CLUSTER.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** Particules autour du portail quand un joueur est à moins de 48 blocs : ça « respire » même fermé. */
    private static void aura(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) {
            return;
        }
        ServerLevel overworld = server.overworld();
        PortalState state = state(overworld);
        if (!state.hasPortal) {
            return;
        }
        BlockPos c = state.center;
        boolean near = false;
        for (ServerPlayer p : overworld.players()) {
            near |= p.blockPosition().closerThan(c, 48);
        }
        if (!near) {
            return;
        }
        double x = c.getX() + 0.5, y = c.getY() + 0.2, z = c.getZ() + 0.5;
        overworld.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 0.5, z, state.open ? 12 : 4, 1.0, 0.3, 1.0, 0.02);
        overworld.sendParticles(ParticleTypes.END_ROD, x, y + 1.5, z, 1, 1.5, 1.0, 1.5, 0.01);
        for (int[] k : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            overworld.sendParticles(ParticleTypes.PORTAL, c.getX() + k[0] + 0.5, c.getY() + 3.8, c.getZ() + k[1] + 0.5, 2, 0.1, 0.2, 0.1, 0.3);
        }
    }

    private static PortalState state(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(PortalState.FACTORY, SAVE_NAME);
    }

    /** Les 12 positions des cadres autour du centre (le centre est le milieu du trou 3x3). */
    private static List<BlockPos> framePositions(BlockPos center) {
        List<BlockPos> list = new ArrayList<>(12);
        for (int i = -1; i <= 1; i++) {
            list.add(center.offset(i, 0, -2));
            list.add(center.offset(i, 0, 2));
            list.add(center.offset(-2, 0, i));
            list.add(center.offset(2, 0, i));
        }
        return list;
    }

    /** Pose les 12 cadres vides (au sommet du temple, ou par commande pour tester). */
    public static void build(ServerLevel level, BlockPos center) {
        for (BlockPos pos : framePositions(center)) {
            level.setBlock(pos, ModBlocks.SPACE_PORTAL_FRAME.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(center.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        PortalState state = state(level.getServer().overworld());
        state.center = center;
        state.hasPortal = true;
        state.open = false;
        state.defenders.clear();
        state.setDirty();
        CobblemonSkyblock.LOGGER.info("Portail de l'Espace posé en {}", center);
    }

    /** Pose le portail au sommet de la colonne centrale (appelé quand le temple est fini). */
    public static void buildOnTop(ServerLevel level, BlockPos column, int scanFromY) {
        // Point le plus haut sur une zone 5x5 (et pas une seule colonne, qui peut tomber dans un trou).
        int top = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                pos.set(column.getX() + dx, scanFromY, column.getZ() + dz);
                while (pos.getY() > level.getMinBuildHeight() && level.getBlockState(pos).isAir()) {
                    pos.move(0, -1, 0);
                }
                top = Math.max(top, pos.getY());
            }
        }
        BlockPos center = new BlockPos(column.getX(), top + 1, column.getZ());
        // Dégage 4 blocs au-dessus pour qu'on puisse marcher autour et entrer.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        build(level, center);
    }

    /**
     * Pose le portail DANS le temple : cherche la plus grande salle couverte (sol plein 5x5, 5 blocs d'air
     * au-dessus, un toit au-dessus), la plus proche du centre. Si aucune salle ne convient, retombe sur le sommet.
     */
    public static BlockPos buildInside(ServerLevel level, BlockPos min, BlockPos max, BlockPos preferred) {
        BlockPos floor = findHall(level, min, max, preferred);
        if (floor == null) {
            CobblemonSkyblock.LOGGER.warn("Aucune salle assez grande dans le temple : portail posé au sommet");
            buildOnTop(level, preferred, max.getY() + 1);
            return null;
        }
        removeExisting(level);
        build(level, floor.above());
        decorate(level, floor.above());
        return floor.above();
    }

    /** Recherche de la salle (une seule fois, à la fin du temple : quelques centaines de milliers de tests). */
    public static BlockPos findHall(ServerLevel level, BlockPos min, BlockPos max, BlockPos preferred) {
        BlockPos best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = min.getX() + 3; x <= max.getX() - 3; x += 2) {
            for (int z = min.getZ() + 3; z <= max.getZ() - 3; z += 2) {
                for (int y = max.getY() - 6; y >= min.getY(); y--) {
                    pos.set(x, y, z);
                    if (!isFloor(level, pos) || !level.getBlockState(pos.above()).isAir()) {
                        continue;
                    }
                    BlockPos floor = pos.immutable();
                    if (!fitsPortal(level, floor) || !hasRoof(level, floor, max.getY())) {
                        continue;
                    }
                    double score = openSpace(level, floor) - Math.sqrt(floor.distSqr(preferred)) * 0.5;
                    if (score > bestScore) {
                        bestScore = score;
                        best = floor;
                    }
                }
            }
        }
        return best;
    }

    private static boolean isFloor(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, net.minecraft.core.Direction.UP);
    }

    /** Sol plein 5x5 et 5 blocs d'air au-dessus (cadres + place pour marcher autour). */
    private static boolean fitsPortal(ServerLevel level, BlockPos floor) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (!isFloor(level, floor.offset(dx, 0, dz))) {
                    return false;
                }
                for (int dy = 1; dy <= 5; dy++) {
                    if (!level.getBlockState(floor.offset(dx, dy, dz)).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Couvert : un bloc plein au-dessus du centre et des 4 coins (sinon c'est une terrasse). */
    private static boolean hasRoof(ServerLevel level, BlockPos floor, int maxY) {
        int[][] points = {{0, 0}, {-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] p : points) {
            boolean roof = false;
            for (int y = floor.getY() + 6; y <= Math.min(maxY, floor.getY() + 40) && !roof; y++) {
                net.minecraft.world.level.block.state.BlockState above =
                        level.getBlockState(new BlockPos(floor.getX() + p[0], y, floor.getZ() + p[1]));
                roof = !above.isAir() && !above.is(Blocks.BARRIER); // une barrière invisible n'est pas un toit
            }
            if (!roof) {
                return false;
            }
        }
        return true;
    }

    /** Air autour (11x8x11, un bloc sur deux) : plus la salle est grande, plus le score est haut. */
    private static int openSpace(ServerLevel level, BlockPos floor) {
        int air = 0;
        for (int dx = -5; dx <= 5; dx += 2) {
            for (int dz = -5; dz <= 5; dz += 2) {
                for (int dy = 1; dy <= 8; dy += 2) {
                    if (level.getBlockState(floor.offset(dx, dy, dz)).isAir()) {
                        air++;
                    }
                }
            }
        }
        return air;
    }

    /** Enlève un ancien portail (pour le déplacer). */
    public static void removeExisting(ServerLevel level) {
        PortalState state = state(level.getServer().overworld());
        if (!state.hasPortal) {
            return;
        }
        for (BlockPos pos : framePositions(state.center)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(state.center.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        state.hasPortal = false;
        state.setDirty();
    }

    static void onEyePlaced(ServerLevel level, BlockPos framePos, Player player) {
        PortalState state = state(level.getServer().overworld());
        if (!state.hasPortal || level != level.getServer().overworld() || state.open || !state.defenders.isEmpty()) {
            return;
        }
        for (BlockPos pos : framePositions(state.center)) {
            BlockState frame = level.getBlockState(pos);
            if (!frame.is(ModBlocks.SPACE_PORTAL_FRAME) || !frame.getValue(SpacePortalFrameBlock.EYE)) {
                return;
            }
        }
        startDefense(level, state);
    }

    /** Debug / Réalisateur : lance la défense tout de suite (portail posé, pas encore ouvert). */
    public static boolean forceDefense(ServerLevel overworld) {
        PortalState state = state(overworld);
        if (!state.hasPortal || state.open || !state.defenders.isEmpty()) {
            return false;
        }
        startDefense(overworld, state);
        return true;
    }

    /** Debug / Réalisateur : ouvre le portail sans combat (plan de secours pendant le tournage). */
    public static boolean forceOpen(ServerLevel overworld) {
        PortalState state = state(overworld);
        if (!state.hasPortal || state.open) {
            return false;
        }
        state.defenders.clear();
        open(overworld, state);
        return true;
    }

    /** Centre du portail (le trou 3x3), ou null s'il n'y en a pas. */
    public static BlockPos portalCenter(ServerLevel overworld) {
        PortalState state = state(overworld);
        return state.hasPortal ? state.center : null;
    }

    public static boolean hasPortal(ServerLevel overworld) {
        return state(overworld).hasPortal;
    }

    /** La vague de Pokémon de l'espace : il faut tous les vaincre ou les capturer. */
    private static void startDefense(ServerLevel level, PortalState state) {
        SkyblockConfig config = SkyblockConfig.get();
        RandomSource random = io.github.yanney.cobblemonskyblock.debug.ModRandom.get(level);
        for (int i = 0; i < config.portalDefenders; i++) {
            String species = config.spacePokemon.get(random.nextInt(config.spacePokemon.size()));
            int lvl = config.portalDefenderMinLevel + random.nextInt(Math.max(1, config.portalDefenderMaxLevel - config.portalDefenderMinLevel + 1));
            PokemonEntity entity = PokemonProperties.Companion.parse(species + " level=" + lvl).createEntity(level, null);
            BlockPos spot = safeSpot(level, state.center, random);
            entity.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360F, 0F);
            // Jamais de disparition naturelle : sinon le portail ne pourrait plus s'ouvrir.
            entity.setPersistenceRequired();
            if (!level.addFreshEntity(entity)) {
                continue;
            }
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.5, 1, 0.5, 0.05);
            state.defenders.add(entity.getUUID());
        }
        state.setDirty();
        level.playSound(null, state.center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.2F);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(state.center, 64)) {
                Show.sign(p, "portal_defense");
            }
        }
    }

    /**
     * Une case où un Pokémon peut se tenir (sol plein + 2 blocs d'air), à 4-10 blocs du portail.
     * À défaut, sur l'anneau de cadres (toujours plein, toujours au bon niveau).
     */
    private static BlockPos safeSpot(ServerLevel level, BlockPos center, RandomSource random) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 4 + random.nextDouble() * 6;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            for (int y = center.getY() + 4; y >= center.getY() - 6; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                if (level.getBlockState(feet.below()).isSolidRender(level, feet.below())
                        && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()) {
                    return feet;
                }
            }
        }
        List<BlockPos> frames = framePositions(center);
        return frames.get(random.nextInt(frames.size())).above();
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel overworld = server.overworld();
        PortalState state = state(overworld);
        if (!state.hasPortal || state.open || state.defenders.isEmpty()) {
            if (bossBar != null) {
                bossBar.removeAllPlayers();
                bossBar = null;
            }
            return;
        }
        if (!overworld.isLoaded(state.center)) {
            return;
        }
        // Un défenseur compte tant qu'il existe, n'est pas K.O. et n'a pas de dresseur (capturé = vaincu).
        // Un défenseur introuvable ne compte comme vaincu que si les entités autour du portail sont chargées
        // (sinon il est juste dans un chunk déchargé, et le portail s'ouvrirait tout seul).
        boolean entitiesLoaded = overworld.areEntitiesLoaded(ChunkPos.asLong(state.center));
        state.defenders.removeIf(uuid -> {
            Entity entity = overworld.getEntity(uuid);
            if (entity == null) {
                return entitiesLoaded;
            }
            return !(entity instanceof PokemonEntity pokemon) || !pokemon.isAlive()
                    || pokemon.getPokemon().isFainted() || pokemon.getOwnerUUID() != null;
        });
        state.setDirty();
        updateBossBar(overworld, state);
        if (state.defenders.isEmpty()) {
            open(overworld, state);
        }
    }

    /** Défenseurs restants, pour un joueur proche du portail pendant la défense. */
    public static Optional<HudPayload.Defense> defenseSeenBy(ServerPlayer player) {
        ServerLevel overworld = player.getServer().overworld();
        PortalState state = state(overworld);
        if (!state.hasPortal || state.open || state.defenders.isEmpty() || player.level() != overworld
                || !player.blockPosition().closerThan(state.center, 96)) {
            return Optional.empty();
        }
        int left = state.defenders.size();
        return Optional.of(new HudPayload.Defense(left, Math.max(left, SkyblockConfig.get().portalDefenders)));
    }

    private static void updateBossBar(ServerLevel level, PortalState state) {
        if (bossBar == null) {
            bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
        }
        int total = Math.max(1, SkyblockConfig.get().portalDefenders);
        bossBar.setName(Component.translatable("bossbar.cobblemonskyblock.portal_defense", state.defenders.size()));
        bossBar.setProgress(Math.min(1F, state.defenders.size() / (float) total));
        // On retire aussi les joueurs partis dans une autre dimension (sinon la barre leur reste collée).
        for (ServerPlayer p : List.copyOf(bossBar.getPlayers())) {
            if (p.level() != level || !p.blockPosition().closerThan(state.center, 96)) {
                bossBar.removePlayer(p);
            }
        }
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(state.center, 96) && !Hud.drawnByClient(p)) {
                bossBar.addPlayer(p);
            }
        }
    }

    private static void open(ServerLevel level, PortalState state) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(state.center.offset(dx, 0, dz), ModBlocks.SPACE_PORTAL.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        state.open = true;
        state.setDirty();
        level.playSound(null, state.center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.sendParticles(ParticleTypes.END_ROD, state.center.getX() + 0.5, state.center.getY() + 1, state.center.getZ() + 0.5, 120, 1.5, 2, 1.5, 0.1);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(state.center, 96)) {
                Show.sign(p, "portal_open");
            }
        }
    }

    /** Envoie le joueur sur la plateforme d'arrivée de l'Espace (créée au premier passage). */
    static void sendToSpace(ServerPlayer player) {
        ServerLevel space = player.server.getLevel(SPACE);
        if (space == null) {
            return;
        }
        SkyblockConfig config = SkyblockConfig.get();
        BlockPos platform = new BlockPos(0, config.spacePlatformY, 0);
        if (space.getBlockState(platform).isAir()) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean border = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    space.setBlock(platform.offset(dx, 0, dz),
                            (border ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS).defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            buildAsteroids(space, platform);
        }
        Meteorite.generateIfNeeded(space);
        player.setPortalCooldown();
        player.resetFallDistance();
        player.teleportTo(space, 0.5, platform.getY() + 1, 0.5, player.getYRot(), 0F);
        space.playSound(null, platform, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.4F);
    }

    /** Petits astéroïdes autour de la plateforme : de la place au sol pour les Pokémon de l'Espace (niv. 55-65). */
    private static final int[][] ASTEROIDS = {
            {-22, -3, -8, 4}, {20, 2, -14, 4}, {-18, 4, 18, 3}, {22, -2, 14, 4}, {0, 6, -26, 5}, {-30, 0, 4, 3}};

    private static void buildAsteroids(ServerLevel space, BlockPos platform) {
        RandomSource random = RandomSource.create(space.getSeed() ^ 0xA57E401DL);
        for (int[] a : ASTEROIDS) {
            BlockPos c = platform.offset(a[0], a[1], a[2]);
            int r = a[3];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    // Dessus plat (on y marche, les Pokémon y apparaissent), dessous en pointe.
                    int depth = (int) Math.round((r - Math.sqrt(x * x + z * z)) * 1.2);
                    if (depth < 0) {
                        continue;
                    }
                    for (int y = -depth; y <= 0; y++) {
                        BlockState block = y == 0
                                ? (random.nextFloat() < 0.2F ? Blocks.CRYING_OBSIDIAN : Blocks.END_STONE).defaultBlockState()
                                : (random.nextFloat() < 0.3F ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState();
                        space.setBlock(c.offset(x, y, z), block, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Sauvegardé avec le monde : où est le portail, s'il est ouvert, et les défenseurs restants. */
    static final class PortalState extends SavedData {
        static final SavedData.Factory<PortalState> FACTORY = new SavedData.Factory<>(PortalState::new, PortalState::load, null);

        boolean hasPortal;
        boolean open;
        BlockPos center = BlockPos.ZERO;
        final List<UUID> defenders = new ArrayList<>();

        static PortalState load(CompoundTag tag, HolderLookup.Provider registries) {
            PortalState state = new PortalState();
            state.hasPortal = tag.getBoolean("hasPortal");
            state.open = tag.getBoolean("open");
            state.center = BlockPos.of(tag.getLong("center"));
            for (Tag uuid : tag.getList("defenders", Tag.TAG_INT_ARRAY)) {
                state.defenders.add(NbtUtils.loadUUID(uuid));
            }
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("hasPortal", hasPortal);
            tag.putBoolean("open", open);
            tag.putLong("center", center.asLong());
            ListTag list = new ListTag();
            for (UUID uuid : defenders) {
                list.add(NbtUtils.createUUID(uuid));
            }
            tag.put("defenders", list);
            return tag;
        }
    }
}

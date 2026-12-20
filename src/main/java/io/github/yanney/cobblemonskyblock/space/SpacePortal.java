package io.github.yanney.cobblemonskyblock.space;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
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
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(), scanFromY, column.getZ());
        while (pos.getY() > level.getMinBuildHeight() && level.getBlockState(pos).isAir()) {
            pos.move(0, -1, 0);
        }
        build(level, pos.above().immutable());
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

    /** La vague de Pokémon de l'espace : il faut tous les vaincre ou les capturer. */
    private static void startDefense(ServerLevel level, PortalState state) {
        SkyblockConfig config = SkyblockConfig.get();
        RandomSource random = level.getRandom();
        for (int i = 0; i < config.portalDefenders; i++) {
            String species = config.spacePokemon.get(random.nextInt(config.spacePokemon.size()));
            int lvl = config.portalDefenderMinLevel + random.nextInt(Math.max(1, config.portalDefenderMaxLevel - config.portalDefenderMinLevel + 1));
            PokemonEntity entity = PokemonProperties.Companion.parse(species + " level=" + lvl).createEntity(level, null);
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 5 + random.nextDouble() * 5;
            entity.moveTo(state.center.getX() + 0.5 + Math.cos(angle) * distance, state.center.getY() + 1,
                    state.center.getZ() + 0.5 + Math.sin(angle) * distance, random.nextFloat() * 360F, 0F);
            level.addFreshEntity(entity);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.5, 1, 0.5, 0.05);
            state.defenders.add(entity.getUUID());
        }
        state.setDirty();
        level.playSound(null, state.center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.2F);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(state.center, 64)) {
                p.sendSystemMessage(Component.translatable("message.cobblemonskyblock.portal_defense"));
            }
        }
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
        state.defenders.removeIf(uuid -> {
            Entity entity = overworld.getEntity(uuid);
            return !(entity instanceof PokemonEntity pokemon) || !pokemon.isAlive()
                    || pokemon.getPokemon().isFainted() || pokemon.getOwnerUUID() != null;
        });
        state.setDirty();
        updateBossBar(overworld, state);
        if (state.defenders.isEmpty()) {
            open(overworld, state);
        }
    }

    private static void updateBossBar(ServerLevel level, PortalState state) {
        if (bossBar == null) {
            bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
        }
        int total = Math.max(1, SkyblockConfig.get().portalDefenders);
        bossBar.setName(Component.translatable("bossbar.cobblemonskyblock.portal_defense", state.defenders.size()));
        bossBar.setProgress(Math.min(1F, state.defenders.size() / (float) total));
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(state.center, 96)) {
                bossBar.addPlayer(p);
            } else {
                bossBar.removePlayer(p);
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
                p.sendSystemMessage(Component.translatable("message.cobblemonskyblock.portal_open"));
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
        }
        Meteorite.generateIfNeeded(space);
        player.setPortalCooldown();
        player.teleportTo(space, 0.5, platform.getY() + 1, 0.5, player.getYRot(), 0F);
        space.playSound(null, platform, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.4F);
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

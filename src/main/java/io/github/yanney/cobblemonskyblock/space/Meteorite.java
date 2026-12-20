package io.github.yanney.cobblemonskyblock.space;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.boss.PokemonBossBar;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.joml.Vector3f;

/**
 * La météorite de Deoxys, dans l'Espace.
 *
 * <ul>
 *   <li>Une boule irrégulière (obsidienne pleureuse, obsidienne, magma, améthyste) générée par le code.</li>
 *   <li>Un <b>cristal violet</b> (bloc d'améthyste) au cœur, accessible par une fissure.</li>
 *   <li>Le <b>faisceau</b> : une vraie balise vanilla cachée dedans, avec un puits de verre violet jusqu'en haut.
 *       Allumé par {@link #activateBeam} (après Méga-Rayquaza, ou par commande).</li>
 *   <li>Casser le cristal : tremblement, particules, et Deoxys en jaillit.</li>
 * </ul>
 */
public final class Meteorite {
    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_meteorite";
    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.65F, 0.2F, 1.0F), 1.6F);

    private Meteorite() {}

    public static void register() {
        // Tant que le faisceau n'est pas allumé, le cristal résiste (on ne saute pas l'étape Rayquaza).
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel server && level.dimension() == SpacePortal.SPACE) {
                MeteoriteState s = state(server);
                if (s.generated && !s.deoxysReleased && !s.beamOn && pos.equals(s.core())) {
                    player.displayClientMessage(Component.translatable("message.cobblemonskyblock.crystal_sealed"), true);
                    return false;
                }
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel server && level.dimension() == SpacePortal.SPACE) {
                MeteoriteState s = state(server);
                if (s.generated && !s.deoxysReleased && s.beamOn && pos.equals(s.core())
                        && state.is(Blocks.AMETHYST_BLOCK)) {
                    releaseDeoxys(server, s, player instanceof ServerPlayer sp ? sp : null);
                }
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(Meteorite::ambient);
        ServerTickEvents.END_SERVER_TICK.register(Meteorite::deoxysBar);
    }

    private static final PokemonBossBar DEOXYS_BAR =
            new PokemonBossBar("bossbar.cobblemonskyblock.deoxys", BossEvent.BossBarColor.PURPLE, 64);

    private static void deoxysBar(MinecraftServer server) {
        if (server.getTickCount() % 10 == 0) {
            ServerLevel space = server.getLevel(SpacePortal.SPACE);
            DEOXYS_BAR.update(space, () -> space == null ? null : state(space).deoxysId);
        }
    }

    static MeteoriteState state(ServerLevel space) {
        return space.getDataStorage().computeIfAbsent(MeteoriteState.FACTORY, SAVE_NAME);
    }

    /** Génère la météorite une seule fois (à la première arrivée dans l'Espace). */
    public static void generateIfNeeded(ServerLevel space) {
        MeteoriteState s = state(space);
        if (s.generated) {
            return;
        }
        SkyblockConfig config = SkyblockConfig.get();
        BlockPos center = new BlockPos(config.meteoriteX, config.meteoriteY, config.meteoriteZ);
        int radius = config.meteoriteRadius;
        RandomSource random = RandomSource.create(space.getSeed() ^ 0xDE0C75L);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -radius - 2; x <= radius + 2; x++) {
            for (int y = -radius - 2; y <= radius + 2; y++) {
                for (int z = -radius - 2; z <= radius + 2; z++) {
                    // Surface bosselée : un peu de bruit sur le rayon.
                    double r = Math.sqrt(x * x + y * y * 1.15 + z * z);
                    double bumpy = radius + Math.sin(x * 0.7) * 0.9 + Math.cos(z * 0.6 + y * 0.4) * 0.9;
                    if (r > bumpy) {
                        continue;
                    }
                    pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    space.setBlock(pos, material(r, bumpy, random), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Cœur : une grande grotte (arène du combat contre Deoxys), sol plat d'obsidienne pleureuse,
        // et un tunnel côté plateforme (vers -Z) pour y entrer en volant.
        int hall = config.meteoriteHallRadius;
        int hallHeight = Math.max(6, hall * 2 / 3);
        for (int x = -hall; x <= hall; x++) {
            for (int z = -hall; z <= hall; z++) {
                double h = (x * x + z * z) / (double) (hall * hall);
                if (h > 1) {
                    continue;
                }
                int ceiling = (int) Math.round(hallHeight * Math.sqrt(1 - h)) + 2;
                for (int y = 0; y <= ceiling; y++) {
                    space.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                // Sol : surtout de l'obsidienne pleureuse (lumineuse) et quelques blocs d'améthyste.
                space.setBlock(center.offset(x, -1, z), random.nextFloat() < 0.15F
                        ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
                // Grappes d'améthyste au plafond (lumière violette).
                if (random.nextFloat() < 0.08F) {
                    space.setBlock(center.offset(x, ceiling, z), Blocks.AMETHYST_CLUSTER.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, net.minecraft.core.Direction.DOWN),
                            Block.UPDATE_CLIENTS);
                }
            }
        }
        for (int z = -hall; z >= -radius - 3; z--) {
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y <= 3; y++) {
                    space.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Le cristal sur un petit socle au centre de la grotte.
        space.setBlock(center.below(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
        space.setBlock(center, Blocks.AMETHYST_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        s.center = center;
        s.generated = true;
        s.setDirty();
        CobblemonSkyblock.LOGGER.info("Météorite de Deoxys générée en {}", center);
    }

    private static BlockState material(double r, double surface, RandomSource random) {
        if (r > surface - 1.5) {
            // Croûte : surtout de l'obsidienne pleureuse (ses gouttes violettes donnent vie à la surface).
            float roll = random.nextFloat();
            if (roll < 0.55F) return Blocks.CRYING_OBSIDIAN.defaultBlockState();
            if (roll < 0.80F) return Blocks.OBSIDIAN.defaultBlockState();
            if (roll < 0.92F) return Blocks.AMETHYST_BLOCK.defaultBlockState();
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        float roll = random.nextFloat();
        if (roll < 0.10F) return Blocks.MAGMA_BLOCK.defaultBlockState();
        if (roll < 0.20F) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        return Blocks.OBSIDIAN.defaultBlockState();
    }

    /**
     * Allume le faisceau : balise sur une pyramide de fer sous le cœur, puits de verre violet jusqu'en haut.
     * Le faisceau vanilla se voit de très loin et ne coûte rien en performances.
     */
    public static void activateBeam(ServerLevel space) {
        generateIfNeeded(space);
        MeteoriteState s = state(space);
        if (s.beamOn) {
            return;
        }
        // 9 balises en carré (3x3) sur une couche de fer 5x5 : un faisceau 3 fois plus large, visible de la plateforme.
        // Sous le sol de la grotte, au fond (côté opposé au tunnel) : le faisceau traverse la grotte, visible de l'intérieur.
        BlockPos beacon = s.center.offset(0, -3, Math.max(4, SkyblockConfig.get().meteoriteHallRadius - 4));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                space.setBlock(beacon.offset(x, -1, z), Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        int top = SkyblockConfig.get().meteoriteRadius + 10;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos b = beacon.offset(x, 0, z);
                space.setBlock(b, Blocks.BEACON.defaultBlockState(), Block.UPDATE_ALL);
                // Tous les blocs pleins au-dessus deviennent du verre violet : le faisceau sort teinté de violet.
                for (int y = 2; y <= top; y++) {
                    if (!space.getBlockState(b.above(y)).isAir()) {
                        space.setBlock(b.above(y), Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
                // Au moins un verre violet pour colorer le faisceau, même si la colonne était vide.
                space.setBlock(b.above(), Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        s.beamOn = true;
        s.setDirty();
    }

    /** Debug / Réalisateur : fait sortir Deoxys sans casser le cristal. */
    public static boolean forceDeoxys(ServerLevel space) {
        generateIfNeeded(space);
        MeteoriteState s = state(space);
        if (s.deoxysReleased) {
            return false;
        }
        space.setBlock(s.core(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        releaseDeoxys(space, s, null);
        return true;
    }

    public static boolean isGenerated(ServerLevel space) {
        return state(space).generated;
    }

    private static void releaseDeoxys(ServerLevel space, MeteoriteState s, ServerPlayer player) {
        s.deoxysReleased = true;
        s.setDirty();
        BlockPos c = s.center;
        space.playSound(null, c, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
        space.playSound(null, c, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.3F);
        space.sendParticles(ParticleTypes.REVERSE_PORTAL, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 300, 2, 2, 2, 0.4);
        space.sendParticles(PURPLE, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 200, 3, 3, 3, 0.1);
        SkyblockConfig config = SkyblockConfig.get();
        PokemonEntity deoxys = PokemonProperties.Companion.parse(config.deoxysProperties).createEntity(space, null);
        deoxys.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0F, 0F);
        deoxys.setPersistenceRequired();
        space.addFreshEntity(deoxys);
        s.deoxysId = deoxys.getUUID();
        s.setDirty();
        for (ServerPlayer p : space.players()) {
            p.sendSystemMessage(Component.translatable("message.cobblemonskyblock.deoxys"));
        }
    }

    /** Particules violettes autour de la météorite tant que Deoxys est dedans (seulement si un joueur est proche). */
    private static void ambient(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        ServerLevel space = server.getLevel(SpacePortal.SPACE);
        if (space == null || space.players().isEmpty()) {
            return;
        }
        MeteoriteState s = state(space);
        if (!s.generated || s.deoxysReleased) {
            return;
        }
        int radius = SkyblockConfig.get().meteoriteRadius;
        for (ServerPlayer p : space.players()) {
            if (p.blockPosition().closerThan(s.center, 256)) {
                space.sendParticles(p, PURPLE, true, s.center.getX() + 0.5, s.center.getY() + 0.5, s.center.getZ() + 0.5,
                        25, radius * 0.6, radius * 0.6, radius * 0.6, 0.02);
            }
        }
    }

    /** Sauvegardé avec la dimension Espace. */
    static final class MeteoriteState extends SavedData {
        static final SavedData.Factory<MeteoriteState> FACTORY = new SavedData.Factory<>(MeteoriteState::new, MeteoriteState::load, null);

        boolean generated;
        boolean beamOn;
        boolean deoxysReleased;
        BlockPos center = BlockPos.ZERO;
        java.util.UUID deoxysId;

        BlockPos core() {
            return center;
        }

        static MeteoriteState load(CompoundTag tag, HolderLookup.Provider registries) {
            MeteoriteState s = new MeteoriteState();
            s.generated = tag.getBoolean("generated");
            s.beamOn = tag.getBoolean("beamOn");
            s.deoxysReleased = tag.getBoolean("deoxysReleased");
            s.center = BlockPos.of(tag.getLong("center"));
            if (tag.hasUUID("deoxys")) {
                s.deoxysId = tag.getUUID("deoxys");
            }
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("generated", generated);
            tag.putBoolean("beamOn", beamOn);
            tag.putBoolean("deoxysReleased", deoxysReleased);
            tag.putLong("center", center.asLong());
            if (deoxysId != null) {
                tag.putUUID("deoxys", deoxysId);
            }
            return tag;
        }
    }
}

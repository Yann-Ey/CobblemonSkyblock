package io.github.yanney.cobblemonskyblock.space;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.boss.PokemonBossBar;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Show;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import kotlin.Unit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.UUID;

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
    private static final int PSYCHIC_PURPLE = 0xB060E0;
    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.65F, 0.2F, 1.0F), 1.6F);
    /** Lueur de surface : poussière de taille maximale (4), d'un violet plus clair pour ressortir sur le noir. */
    private static final DustParticleOptions AURA = new DustParticleOptions(new Vector3f(0.8F, 0.45F, 1.0F), 4.0F);

    private Meteorite() {}

    public static void register() {
        // Tant que le faisceau n'est pas allumé, le cristal résiste (on ne saute pas l'étape Rayquaza).
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel server && level.dimension() == SpacePortal.SPACE) {
                MeteoriteState s = state(server);
                if (s.generated && !s.deoxysReleased && !s.beamOn && pos.equals(s.core())) {
                    if (player instanceof ServerPlayer sp) {
                        Show.notice(sp, Items.AMETHYST_CLUSTER, "crystal_sealed");
                    }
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
        ServerTickEvents.END_SERVER_TICK.register(Meteorite::finale);
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL, event -> {
            ServerLevel space = event.getPlayer().getServer().getLevel(SpacePortal.SPACE);
            if (space != null && event.getPokemon().getUuid().equals(state(space).deoxysPokemon)) {
                planFinale(event.getPlayer());
            }
            return Unit.INSTANCE;
        });
    }

    private static final PokemonBossBar DEOXYS_BAR =
            new PokemonBossBar("bossbar.cobblemonskyblock.deoxys", BossEvent.BossBarColor.PURPLE, PSYCHIC_PURPLE, 64);

    /** Deoxys capturé, c'est la fin : le Panthéon arrive un peu après, le temps que Deoxys rejoigne l'équipe. */
    private static final int FINALE_DELAY_TICKS = 40;
    private static UUID finalePlayer;
    private static int finaleAt;

    static void planFinale(ServerPlayer player) {
        finalePlayer = player.getUUID();
        finaleAt = player.getServer().getTickCount() + FINALE_DELAY_TICKS;
    }

    private static void finale(MinecraftServer server) {
        if (finalePlayer == null || server.getTickCount() < finaleAt) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(finalePlayer);
        finalePlayer = null;
        if (player != null) {
            Show.hall(player);
        }
    }

    /** Ce que ce joueur doit voir du boss en ce moment. */
    public static Optional<HudPayload.Boss> bossSeenBy(ServerPlayer player) {
        return DEOXYS_BAR.seenBy(player);
    }

    /** Le faisceau est allumé : où aller, tant que le joueur n'est pas arrivé et que Deoxys dort encore. */
    public static Optional<BlockPos> markerFor(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel space) || space.dimension() != SpacePortal.SPACE) {
            return Optional.empty();
        }
        MeteoriteState s = state(space);
        double distance = Math.sqrt(player.blockPosition().distSqr(s.center));
        return showsMarker(s.beamOn, s.deoxysReleased, distance, SkyblockConfig.get().meteoriteRadius) ? Optional.of(s.center) : Optional.empty();
    }

    public static boolean showsMarker(boolean beamOn, boolean deoxysReleased, double distance, int radius) {
        return beamOn && !deoxysReleased && distance >= radius + 4;
    }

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
        // Pas de balise : un bloc invisible sous le sol de la grotte, et le client dessine le faisceau
        // (voir MeteorBeamRenderer). Il traverse la grotte et sort par le haut de la météorite.
        BlockPos source = beamSource(s.center);
        space.setBlock(source, io.github.yanney.cobblemonskyblock.registry.ModBlocks.METEOR_BEAM.defaultBlockState(), Block.UPDATE_ALL);
        s.beamOn = true;
        s.setDirty();
    }

    /** Sous le sol de la grotte, au fond (côté opposé au tunnel). */
    static BlockPos beamSource(BlockPos center) {
        return center.offset(0, -2, Math.max(4, SkyblockConfig.get().meteoriteHallRadius - 4));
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
        s.deoxysPokemon = deoxys.getPokemon().getUuid();
        s.setDirty();
        for (ServerPlayer p : space.players()) {
            Show.boss(p, deoxys.getPokemon(), PSYCHIC_PURPLE, "deoxys");
        }
    }

    /** Particules violettes autour de la météorite tant que Deoxys est dedans (seulement si un joueur est proche). */
    private static void ambient(MinecraftServer server) {
        if (server.getTickCount() % 4 != 0) {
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
        // Lueur violette sur la SURFACE de la météorite (pas à l'intérieur de la roche, où on ne la voyait plus
        // en s'approchant) : des points tirés au hasard sur une sphère juste au-dessus de la croûte.
        double shell = SkyblockConfig.get().meteoriteRadius + 2.5;
        RandomSource random = space.getRandom();
        for (ServerPlayer p : space.players()) {
            if (!p.blockPosition().closerThan(s.center, 320)) {
                continue;
            }
            for (int i = 0; i < 160; i++) {
                double u = random.nextDouble() * 2 - 1;
                double theta = random.nextDouble() * Math.PI * 2;
                double r = Math.sqrt(1 - u * u);
                double x = s.center.getX() + 0.5 + shell * r * Math.cos(theta);
                double y = s.center.getY() + 0.5 + shell * u / Math.sqrt(1.15);
                double z = s.center.getZ() + 0.5 + shell * r * Math.sin(theta);
                // Grosses poussières violettes (taille max) + quelques étincelles blanches lumineuses dans le noir.
                space.sendParticles(p, i % 8 == 0 ? ParticleTypes.END_ROD : AURA, true, x, y, z, 1, 0.4, 0.4, 0.4, 0.0);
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
        UUID deoxysId;
        /** Le Pokémon lui-même : il garde cet identifiant une fois capturé, contrairement à l'entité. */
        UUID deoxysPokemon;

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
            if (tag.hasUUID("deoxysPokemon")) {
                s.deoxysPokemon = tag.getUUID("deoxysPokemon");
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
            if (deoxysPokemon != null) {
                tag.putUUID("deoxysPokemon", deoxysPokemon);
            }
            return tag;
        }
    }
}

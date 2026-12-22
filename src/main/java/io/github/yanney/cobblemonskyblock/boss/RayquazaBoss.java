package io.github.yanney.cobblemonskyblock.boss;

import com.cobblemon.mod.common.battles.ShowdownActionResponse;

import com.cobblemon.mod.common.battles.MoveActionResponse;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonBehaviourFlag;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Show;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import kotlin.Unit;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Optional;
import java.util.UUID;

/**
 * Rayquaza, gardien de l'Espace.
 *
 * <ol>
 *   <li>À la première arrivée dans l'Espace, après {@code rayquazaDelayTicks}, un rugissement :
 *       Rayquaza (niveau 80) descend face à la plateforme. Barre de boss verte.</li>
 *   <li>Quelques secondes après le début du combat, il <b>méga-évolue</b> (avec Mega Showdown).</li>
 *   <li>Quand il est capturé (ou K.O.), le <b>faisceau violet</b> de la météorite s'allume au loin.</li>
 * </ol>
 * Plan de secours : {@code /oneblock debug declencher rayquaza}.
 */
public final class RayquazaBoss {
    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_rayquaza";
    private static final int SKY_GREEN = 0x58C86A;
    private static final PokemonBossBar BAR =
            new PokemonBossBar("bossbar.cobblemonskyblock.rayquaza", BossEvent.BossBarColor.GREEN, SKY_GREEN, 96);

    /** Combat en cours contre Rayquaza, en attente de la Méga-Évolution. */
    /** Rayquaza (uuid du Pokémon) qui doit méga-évoluer à sa prochaine attaque, dans le combat en cours. */
    private static java.util.UUID megaTarget;

    private RayquazaBoss() {}

    public static void register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (destination.dimension() == SpacePortal.SPACE) {
                RayquazaState s = state(destination.getServer());
                if (s.appearAt == 0 && s.rayquazaId == null && !s.defeated) {
                    s.appearAt = destination.getGameTime() + Math.max(1, SkyblockConfig.get().rayquazaDelayTicks);
                    s.setDirty();
                    Show.sign(player, "space");
                }
            }
        });
        CobblemonEvents.BATTLE_STARTED_POST.subscribe(Priority.NORMAL, event -> {
            onBattleStarted(event.getBattle());
            return Unit.INSTANCE;
        });
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL, event -> {
            RayquazaState s = state(event.getPlayer().getServer());
            if (s.pokemonId != null && s.pokemonId.equals(event.getPokemon().getUuid())) {
                finish(event.getPlayer().getServer(), s);
            }
            return Unit.INSTANCE;
        });
        ServerTickEvents.END_SERVER_TICK.register(RayquazaBoss::tick);
    }

    /** Ce que ce joueur doit voir du boss en ce moment. */
    public static Optional<HudPayload.Boss> bossSeenBy(ServerPlayer player) {
        return BAR.seenBy(player);
    }

    static RayquazaState state(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RayquazaState.FACTORY, SAVE_NAME);
    }

    /** Fait apparaître Rayquaza tout de suite (debug / plan de secours). */
    public static boolean forceAppear(ServerLevel space) {
        RayquazaState s = state(space.getServer());
        if (s.rayquazaId != null || s.defeated) {
            return false;
        }
        appear(space, s);
        return true;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel space = server.getLevel(SpacePortal.SPACE);
        if (space == null) {
            return;
        }
        RayquazaState s = state(server);
        if (s.appearAt > 0 && s.rayquazaId == null && !s.defeated && space.getGameTime() >= s.appearAt) {
            appear(space, s);
        }
        if (server.getTickCount() % 10 == 0 && s.rayquazaId != null && !s.defeated) {
            BAR.update(space, () -> s.rayquazaId);
            // K.O. ou disparu alors que la zone est chargée : on ne bloque pas la suite de l'aventure.
            if (space.getEntity(s.rayquazaId) instanceof PokemonEntity rayquaza) {
                // Tombé dans le vide (il a cessé de voler) : on le remet au-dessus de son arène.
                if (rayquaza.getY() < SkyblockConfig.get().spacePlatformY - 30 && !rayquaza.isBattling()) {
                    BlockPos back = arenaCenter().above(6);
                    rayquaza.teleportTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5);
                    rayquaza.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                    rayquaza.setBehaviourFlag(PokemonBehaviourFlag.FLYING, true);
                }
                s.lastPos = rayquaza.blockPosition();
                if (!rayquaza.isBattling()) {
                    ensureDragonAscent(rayquaza.getPokemon());
                }
                if (rayquaza.getPokemon().isFainted() || !rayquaza.isAlive()) {
                    finish(server, s);
                }
            } else if (space.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(s.lastPos))) {
                finish(server, s);
            }
        }
    }

    private static void appear(ServerLevel space, RayquazaState s) {
        SkyblockConfig config = SkyblockConfig.get();
        BlockPos arena = buildArena(space);
        BlockPos spot = arena.above(6);
        PokemonEntity rayquaza = PokemonProperties.Companion.parse(config.rayquazaProperties).createEntity(space, null);
        rayquaza.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 180F, 0F);
        rayquaza.setPersistenceRequired();
        ensureDragonAscent(rayquaza.getPokemon());
        // Il vole dès son arrivée ; s'il se pose, c'est sur l'arène (jamais dans le vide).
        rayquaza.setBehaviourFlag(PokemonBehaviourFlag.FLYING, true);
        if (!space.addFreshEntity(rayquaza)) {
            return;
        }
        s.rayquazaId = rayquaza.getUUID();
        s.pokemonId = rayquaza.getPokemon().getUuid();
        s.lastPos = spot;
        s.appearAt = 0;
        s.setDirty();
        space.playSound(null, spot, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.8F);
        space.sendParticles(ParticleTypes.END_ROD, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 150, 4, 4, 4, 0.2);
        for (ServerPlayer p : space.players()) {
            Show.boss(p, rayquaza.getPokemon(), SKY_GREEN, "rayquaza");
        }
        CobblemonSkyblock.LOGGER.info("Rayquaza est apparu en {}", spot);
    }

    /** Centre de l'arène de Rayquaza : un îlot flottant à 24 blocs devant la plateforme d'arrivée, relié par un pont. */
    private static BlockPos arenaCenter() {
        return new BlockPos(0, SkyblockConfig.get().spacePlatformY, 24);
    }

    private static final int ARENA_RADIUS = 8;

    private static BlockPos buildArena(ServerLevel space) {
        BlockPos center = arenaCenter();
        int r2 = ARENA_RADIUS * ARENA_RADIUS;
        for (int dx = -ARENA_RADIUS; dx <= ARENA_RADIUS; dx++) {
            for (int dz = -ARENA_RADIUS; dz <= ARENA_RADIUS; dz++) {
                int d = dx * dx + dz * dz;
                if (d > r2 + ARENA_RADIUS) {
                    continue; // îlot arrondi
                }
                boolean edge = d > (ARENA_RADIUS - 1) * (ARENA_RADIUS - 1);
                space.setBlock(center.offset(dx, 0, dz),
                        (edge ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS).defaultBlockState(), Block.UPDATE_CLIENTS);
                // Rebord d'un bloc : on ne tombe pas en reculant pendant le combat.
                if (edge) {
                    space.setBlock(center.offset(dx, 1, dz), Blocks.PURPUR_SLAB.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Pont de 3 blocs entre la plateforme d'arrivée (bord en z = 3) et l'arène, avec des bords en dalles.
        int arenaNear = center.getZ() - ARENA_RADIUS;
        for (int z = 4; z <= arenaNear; z++) {
            for (int x = -2; x <= 2; x++) {
                BlockPos p = new BlockPos(x, center.getY(), z);
                boolean side = Math.abs(x) == 2;
                space.setBlock(p, (side ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS).defaultBlockState(), Block.UPDATE_CLIENTS);
                space.setBlock(p.above(), side ? Blocks.PURPUR_SLAB.defaultBlockState() : Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
        }
        // Ouverture du rebord de l'arène au bout du pont.
        for (int x = -1; x <= 1; x++) {
            for (int z = arenaNear; z <= arenaNear + 2; z++) {
                space.setBlock(new BlockPos(x, center.getY() + 1, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return center;
    }

    private static void onBattleStarted(PokemonBattle battle) {
        MinecraftServer server = battle.getPlayers().isEmpty() ? null : battle.getPlayers().get(0).getServer();
        if (server == null) {
            return;
        }
        RayquazaState s = state(server);
        if (s.pokemonId == null || s.defeated) {
            return;
        }
        for (BattleActor actor : battle.getActors()) {
            for (BattlePokemon bp : actor.getPokemonList()) {
                if (s.pokemonId.equals(bp.getOriginalPokemon().getUuid())) {
                    megaTarget = MegaShowdownCompat.isLoaded() ? s.pokemonId : null;
                    return;
                }
            }
        }
    }

    /**
     * Appelé (mixin) quand un camp envoie ses choix à Showdown. Rayquaza sauvage : sa première attaque se fait
     * avec la Méga-Évolution, comme un dresseur qui appuie sur « Méga ». C'est Showdown qui le transforme
     * (vrai Méga-Rayquaza en combat : Delta Stream, stats Méga) et Mega Showdown qui change le modèle.
     * Il faut que Rayquaza connaisse Draco-Ascension (ajoutée à son apparition).
     */
    public static void onActionResponses(BattleActor actor, java.util.List<? extends ShowdownActionResponse> responses) {
        java.util.UUID target = megaTarget;
        if (target == null || actor.getRequest() == null) {
            return;
        }
        java.util.List<com.cobblemon.mod.common.battles.ShowdownMoveset> active = actor.getRequest().getActive();
        if (active == null) {
            return;
        }
        for (int i = 0; i < responses.size() && i < actor.getActivePokemon().size() && i < active.size(); i++) {
            BattlePokemon bp = actor.getActivePokemon().get(i).getBattlePokemon();
            if (bp == null || !target.equals(bp.getOriginalPokemon().getUuid())) {
                continue;
            }
            if (responses.get(i) instanceof MoveActionResponse move && move.getGimmickID() == null && active.get(i).getCanMegaEvo()) {
                move.setGimmickID("mega");
                megaTarget = null;
                PokemonEntity entity = bp.getEntity();
                if (entity != null && entity.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 2, entity.getZ(), 200, 3, 3, 3, 0.3);
                    level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 3.0F, 0.6F);
                }
                for (ServerPlayer p : actor.getBattle().getPlayers()) {
                    Show.sign(p, "rayquaza_mega");
                }
                CobblemonSkyblock.LOGGER.info("Rayquaza méga-évolue (choix « mega » envoyé à Showdown)");
            }
        }
    }

    /** Draco-Ascension (Dragon Ascent) : sans elle, Showdown refuse la Méga-Évolution de Rayquaza. */
    static void ensureDragonAscent(com.cobblemon.mod.common.pokemon.Pokemon pokemon) {
        if (!MegaShowdownCompat.isLoaded()) {
            return;
        }
        for (com.cobblemon.mod.common.api.moves.Move m : pokemon.getMoveSet().getMoves()) {
            if (m.getName().equals("dragonascent")) {
                return;
            }
        }
        com.cobblemon.mod.common.api.moves.MoveTemplate template = com.cobblemon.mod.common.api.moves.Moves.getByName("dragonascent");
        if (template != null) {
            pokemon.getMoveSet().setMove(3, template.create());
        }
    }

    /** Rayquaza capturé (ou K.O.) : le faisceau de la météorite s'allume. */
    private static void finish(MinecraftServer server, RayquazaState s) {
        if (s.defeated) {
            return;
        }
        s.defeated = true;
        s.setDirty();
        BAR.clear();
        ServerLevel space = server.getLevel(SpacePortal.SPACE);
        if (space != null) {
            Meteorite.activateBeam(space);
            for (ServerPlayer p : space.players()) {
                Show.sign(p, "beam_rises");
            }
        }
    }

    /** Sauvegardé avec l'Overworld. */
    static final class RayquazaState extends SavedData {
        static final SavedData.Factory<RayquazaState> FACTORY = new SavedData.Factory<>(RayquazaState::new, RayquazaState::load, null);

        long appearAt;
        UUID rayquazaId;
        UUID pokemonId;
        BlockPos lastPos = BlockPos.ZERO;
        boolean defeated;

        static RayquazaState load(CompoundTag tag, HolderLookup.Provider registries) {
            RayquazaState s = new RayquazaState();
            s.appearAt = tag.getLong("appearAt");
            if (tag.hasUUID("entity")) {
                s.rayquazaId = tag.getUUID("entity");
            }
            if (tag.hasUUID("pokemon")) {
                s.pokemonId = tag.getUUID("pokemon");
            }
            s.lastPos = BlockPos.of(tag.getLong("lastPos"));
            s.defeated = tag.getBoolean("defeated");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLong("appearAt", appearAt);
            if (rayquazaId != null) {
                tag.putUUID("entity", rayquazaId);
            }
            if (pokemonId != null) {
                tag.putUUID("pokemon", pokemonId);
            }
            tag.putLong("lastPos", lastPos.asLong());
            tag.putBoolean("defeated", defeated);
            return tag;
        }
    }
}

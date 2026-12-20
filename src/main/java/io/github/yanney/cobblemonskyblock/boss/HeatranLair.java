package io.github.yanney.cobblemonskyblock.boss;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.spawning.SpawnBalance;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Boss du Nether : Heatran sort d'un bassin de lave.
 *
 * <ol>
 *   <li>La première fois qu'un joueur verse un seau de lave dans le Nether (monde One Block)…</li>
 *   <li>…le bassin bouillonne ({@code heatranEmergeTicks}) : flammes, grondements, message ;</li>
 *   <li>Heatran en sort (niveau 50 par défaut), avec une barre de boss. Il est capturable.</li>
 * </ol>
 * Une seule fois par monde (sauvegardé avec l'Overworld). Plan de secours : {@code /oneblock debug declencher heatran}.
 */
public final class HeatranLair {
    private static final String SAVE_NAME = CobblemonSkyblock.MOD_ID + "_heatran";
    private static final PokemonBossBar BAR = new PokemonBossBar("bossbar.cobblemonskyblock.heatran", BossEvent.BossBarColor.RED, 64);
    /** Joueur qui vient de verser de la lave : on cherche le bassin au tick suivant. */
    private static UUID pendingPlayer;

    private HeatranLair() {}

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel server && level.dimension() == Level.NETHER
                    && stack.is(Items.LAVA_BUCKET) && SpawnBalance.isOneBlock(server) && !state(server.getServer()).triggered) {
                pendingPlayer = player.getUUID();
            }
            return InteractionResultHolder.pass(stack);
        });
        ServerTickEvents.END_SERVER_TICK.register(HeatranLair::tick);
    }

    /** Identifiant de Heatran une fois sorti (pour les tests et la barre de boss), sinon {@code null}. */
    public static UUID heatranId(MinecraftServer server) {
        return state(server).heatranId;
    }

    /** Un seul état par monde, rangé avec l'Overworld (le bassin garde sa dimension). */
    static HeatranState state(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(HeatranState.FACTORY, SAVE_NAME);
    }

    private static void tick(MinecraftServer server) {
        HeatranState s = state(server);
        if (pendingPlayer != null) {
            UUID id = pendingPlayer;
            pendingPlayer = null;
            ServerLevel nether = server.getLevel(Level.NETHER);
            if (!s.triggered && nether != null && nether.getEntity(id) instanceof ServerPlayer player) {
                BlockPos lava = findLavaSource(nether, player.blockPosition());
                if (lava != null) {
                    start(nether, s, lava);
                }
            }
        }
        if (!s.triggered) {
            return;
        }
        ServerLevel level = server.getLevel(s.dimension);
        if (level == null) {
            return;
        }
        if (s.heatranId == null && s.emergeAt > 0) {
            bubble(level, s);
        }
        if (server.getTickCount() % 10 == 0) {
            BAR.update(level, () -> s.heatranId);
        }
    }

    /** La lave versée est à portée de bras : on cherche une source dans un cube de 6 blocs autour du joueur. */
    private static BlockPos findLavaSource(ServerLevel level, BlockPos around) {
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-6, -6, -6), around.offset(6, 6, 6))) {
            if (level.getFluidState(pos).is(Fluids.LAVA) && level.getFluidState(pos).isSource()) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Lance le bouillonnement (aussi utilisé par la commande de debug). */
    public static boolean start(ServerLevel nether, BlockPos lava) {
        HeatranState s = state(nether.getServer());
        if (s.triggered) {
            return false;
        }
        start(nether, s, lava);
        return true;
    }

    private static void start(ServerLevel nether, HeatranState s, BlockPos lava) {
        s.triggered = true;
        s.dimension = nether.dimension();
        s.pool = lava;
        s.emergeAt = nether.getGameTime() + Math.max(1, SkyblockConfig.get().heatranEmergeTicks);
        s.setDirty();
        nether.playSound(null, lava, SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (ServerPlayer p : nether.players()) {
            if (p.blockPosition().closerThan(lava, 64)) {
                p.sendSystemMessage(Component.translatable("message.cobblemonskyblock.heatran_rumble"));
            }
        }
    }

    private static void bubble(ServerLevel nether, HeatranState s) {
        BlockPos c = s.pool;
        if (!nether.isLoaded(c)) {
            return;
        }
        if (nether.getGameTime() % 5 == 0) {
            nether.sendParticles(ParticleTypes.LAVA, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 6, 0.6, 0.2, 0.6, 0.1);
            nether.sendParticles(ParticleTypes.FLAME, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 10, 0.8, 0.5, 0.8, 0.02);
        }
        if (nether.getGameTime() % 20 == 0) {
            nether.playSound(null, c, SoundEvents.LAVA_POP, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        if (nether.getGameTime() < s.emergeAt) {
            return;
        }
        PokemonEntity heatran = PokemonProperties.Companion.parse(SkyblockConfig.get().heatranProperties).createEntity(nether, null);
        heatran.moveTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 0F, 0F);
        heatran.setPersistenceRequired();
        if (!nether.addFreshEntity(heatran)) {
            return;
        }
        s.heatranId = heatran.getUUID();
        s.emergeAt = 0;
        s.setDirty();
        nether.sendParticles(ParticleTypes.LAVA, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 60, 1.5, 1, 1.5, 0.3);
        nether.playSound(null, c, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
        for (ServerPlayer p : nether.players()) {
            if (p.blockPosition().closerThan(c, 64)) {
                p.sendSystemMessage(Component.translatable("message.cobblemonskyblock.heatran"));
            }
        }
        CobblemonSkyblock.LOGGER.info("Heatran est sorti de la lave en {}", c);
    }

    /** Sauvegardé avec le Nether. */
    static final class HeatranState extends SavedData {
        static final SavedData.Factory<HeatranState> FACTORY = new SavedData.Factory<>(HeatranState::new, HeatranState::load, null);

        boolean triggered;
        ResourceKey<Level> dimension = Level.NETHER;
        BlockPos pool = BlockPos.ZERO;
        long emergeAt;
        UUID heatranId;

        static HeatranState load(CompoundTag tag, HolderLookup.Provider registries) {
            HeatranState s = new HeatranState();
            s.triggered = tag.getBoolean("triggered");
            s.pool = BlockPos.of(tag.getLong("pool"));
            if (tag.contains("dimension")) {
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
                if (id != null) {
                    s.dimension = ResourceKey.create(Registries.DIMENSION, id);
                }
            }
            s.emergeAt = tag.getLong("emergeAt");
            if (tag.hasUUID("heatran")) {
                s.heatranId = tag.getUUID("heatran");
            }
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("triggered", triggered);
            tag.putLong("pool", pool.asLong());
            tag.putString("dimension", dimension.location().toString());
            tag.putLong("emergeAt", emergeAt);
            if (heatranId != null) {
                tag.putUUID("heatran", heatranId);
            }
            return tag;
        }
    }
}

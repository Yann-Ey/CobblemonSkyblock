package io.github.yanney.cobblemonskyblock.boss;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.display.Hud;
import io.github.yanney.cobblemonskyblock.display.Show;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Barre de boss qui suit la vie d'un Pokémon sauvage (Heatran, Deoxys…).
 * Visible des joueurs à moins de {@code range} blocs dans la même dimension ; disparaît quand le Pokémon
 * est capturé, K.O. ou n'existe plus. Le client du mod la dessine lui-même ({@link Hud}) ; les autres ont celle de Minecraft.
 */
public final class PokemonBossBar {
    private final String nameKey;
    private final BossEvent.BossBarColor color;
    private final double range;
    /** Couleur de la jauge dessinée par le mod (rouge, vert, bleu). */
    private final int tint;
    private ServerBossEvent bar;
    /** Boss en vie à la dernière mise à jour. */
    private PokemonEntity current;

    public PokemonBossBar(String nameKey, BossEvent.BossBarColor color, int tint, double range) {
        this.nameKey = nameKey;
        this.color = color;
        this.tint = tint;
        this.range = range;
    }

    /** À appeler régulièrement (toutes les 10 ticks suffit). */
    public void update(ServerLevel level, Supplier<UUID> id) {
        PokemonEntity boss = null;
        UUID uuid = level == null ? null : id.get();
        if (uuid != null && level.getEntity(uuid) instanceof PokemonEntity entity
                && entity.isAlive() && entity.getOwnerUUID() == null && !entity.getPokemon().isFainted()) {
            boss = entity;
        }
        if (boss == null) {
            clear();
            return;
        }
        current = boss;
        if (bar == null) {
            bar = new ServerBossEvent(Component.translatable(nameKey), color, BossEvent.BossBarOverlay.PROGRESS);
        }
        bar.setProgress(health(boss));
        for (ServerPlayer p : List.copyOf(bar.getPlayers())) {
            if (p.level() != level || p.distanceTo(boss) > range) {
                bar.removePlayer(p);
            }
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceTo(boss) <= range && !Hud.drawnByClient(p)) {
                bar.addPlayer(p);
            }
        }
    }

    private static float health(PokemonEntity boss) {
        float max = Math.max(1, boss.getPokemon().getMaxHealth());
        return Math.max(0F, Math.min(1F, boss.getPokemon().getCurrentHealth() / max));
    }

    /** Ce que ce joueur doit voir du boss, s'il est à portée. */
    public Optional<HudPayload.Boss> seenBy(ServerPlayer player) {
        if (current == null || current.isRemoved() || player.level() != current.level() || player.distanceTo(current) > range) {
            return Optional.empty();
        }
        return Optional.of(new HudPayload.Boss(Show.mon(current.getPokemon()), Math.round(health(current) * 1000), tint));
    }

    public void clear() {
        current = null;
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }
}

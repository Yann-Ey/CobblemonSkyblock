package io.github.yanney.cobblemonskyblock.boss;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Barre de boss qui suit la vie d'un Pokémon sauvage (Heatran, Deoxys…).
 * Visible des joueurs à moins de {@code range} blocs dans la même dimension ; disparaît quand le Pokémon
 * est capturé, K.O. ou n'existe plus.
 */
public final class PokemonBossBar {
    private final String nameKey;
    private final BossEvent.BossBarColor color;
    private final double range;
    private ServerBossEvent bar;

    public PokemonBossBar(String nameKey, BossEvent.BossBarColor color, double range) {
        this.nameKey = nameKey;
        this.color = color;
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
        if (bar == null) {
            bar = new ServerBossEvent(Component.translatable(nameKey), color, BossEvent.BossBarOverlay.PROGRESS);
        }
        float max = Math.max(1, boss.getPokemon().getMaxHealth());
        bar.setProgress(Math.max(0F, Math.min(1F, boss.getPokemon().getCurrentHealth() / max)));
        for (ServerPlayer p : List.copyOf(bar.getPlayers())) {
            if (p.level() != level || p.distanceTo(boss) > range) {
                bar.removePlayer(p);
            }
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceTo(boss) <= range) {
                bar.addPlayer(p);
            }
        }
    }

    public void clear() {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }
}

package io.github.yanney.cobblemonskyblock.pokemon;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.ItemDropEntry;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.spawning.SpawnBalance;
import kotlin.Unit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Les objets d'un Pokémon vaincu apparaissent sur le joueur, qui les ramasse aussitôt.
 *
 * <p>Pas la méthode « to-inventory » de Cobblemon : elle détruit l'objet quand l'inventaire est plein, écrit dans le
 * chat, et ne connaît pas le joueur quand c'est son Pokémon qui a frappé hors combat (Fight or Flight).</p>
 */
public final class DropsToPlayer {
    private DropsToPlayer() {}

    public static void register() {
        // En dernier, pour prendre aussi les objets ajoutés par RareDrops.
        CobblemonEvents.LOOT_DROPPED.subscribe(Priority.LOWEST, event -> {
            if (!SkyblockConfig.get().pokemonDropsToInventory || event.isCanceled()
                    || !(event.getEntity() instanceof PokemonEntity pokemon)
                    || !(pokemon.level() instanceof ServerLevel level) || !SpawnBalance.isOneBlock(level)) {
                return Unit.INSTANCE;
            }
            ServerPlayer player = event.getPlayer() != null ? event.getPlayer() : winner(pokemon);
            if (player == null || player.level() != level || !player.isAlive()) return Unit.INSTANCE;
            event.cancel();
            give(List.copyOf(event.getDrops()), pokemon, level, player);
            return Unit.INSTANCE;
        });
    }

    /** Le joueur, ou le dresseur du Pokémon, qui a frappé en dernier. */
    public static ServerPlayer winner(PokemonEntity defeated) {
        ServerPlayer player = trainer(defeated.getKillCredit());
        if (player != null) return player;
        DamageSource source = defeated.getLastDamageSource();
        return source == null ? null : trainer(source.getEntity());
    }

    private static ServerPlayer trainer(Entity attacker) {
        if (attacker instanceof ServerPlayer player) return player;
        return attacker instanceof PokemonEntity pokemon && pokemon.getOwner() instanceof ServerPlayer owner ? owner : null;
    }

    private static void give(List<DropEntry> drops, PokemonEntity pokemon, ServerLevel level, ServerPlayer player) {
        for (DropEntry drop : drops) {
            // Cobblemon pose l'objet sur l'entité indiquée : le joueur à la place du Pokémon vaincu.
            boolean item = drop instanceof ItemDropEntry;
            drop.drop(item ? player : pokemon, level, item ? player.position() : pokemon.position(), player);
        }
        // L'objet tenu par le Pokémon vient d'être posé à part, juste avant.
        ItemStack held = pokemon.getPokemon().heldItem();
        if (held.isEmpty()) return;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, pokemon.getBoundingBox().inflate(1),
                item -> item.tickCount == 0 && ItemStack.isSameItem(item.getItem(), held))) {
            item.setPos(player.position());
            item.setNoPickUpDelay();
        }
    }
}

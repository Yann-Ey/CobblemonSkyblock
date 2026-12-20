package io.github.yanney.cobblemonskyblock.pokemon;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Seau vide sur un Limagma ou un Volcaropod = seau de lave.
 * Chaque Pokémon a un temps de recharge (config {@code lavaCooldownSeconds}).
 */
public final class LavaMilking {
    /** UUID du Pokémon → tick de jeu à partir duquel il redonne de la lave. */
    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    private LavaMilking() {}

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Items.BUCKET) || !(entity instanceof PokemonEntity pokemon)) {
                return InteractionResult.PASS;
            }
            String species = pokemon.getPokemon().getSpecies().getResourceIdentifier().getPath();
            if (!SkyblockConfig.get().lavaPokemon.contains(species)) {
                return InteractionResult.PASS;
            }
            if (!(level instanceof ServerLevel server)) {
                return InteractionResult.SUCCESS;
            }
            long now = server.getGameTime();
            long ready = READY_AT.getOrDefault(pokemon.getUUID(), 0L);
            if (now < ready) {
                long seconds = (ready - now) / 20 + 1;
                player.displayClientMessage(Component.translatable("message.cobblemonskyblock.lava_cooldown", seconds), true);
                return InteractionResult.FAIL;
            }
            READY_AT.put(pokemon.getUUID(), now + SkyblockConfig.get().lavaCooldownSeconds * 20L);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.LAVA_BUCKET)));
            level.playSound(null, pokemon.blockPosition(), SoundEvents.BUCKET_FILL_LAVA, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.SUCCESS;
        });
    }
}

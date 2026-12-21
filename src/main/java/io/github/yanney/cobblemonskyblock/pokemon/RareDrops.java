package io.github.yanney.cobblemonskyblock.pokemon;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.drop.ItemDropEntry;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import kotlin.Unit;
import net.minecraft.resources.ResourceLocation;

/**
 * Drops rares ajoutés pour débloquer l'île.
 * Racaillou et Nodulithe : 1-2 pierres en plus (sinon seuls Onix et Dolman en donnent).
 * Magicarpe : petite chance de lâcher le modèle de forge de la Poké Canne (introuvable sinon, il vient des structures).
 */
public final class RareDrops {
    private static final ResourceLocation COBBLESTONE = ResourceLocation.parse("minecraft:cobblestone");
    /** Pokémon de roche qui lâchent aussi 1-2 pierres (choix de Yann, 21/12 : 0 pierre en 2 h sans ça). */
    private static final java.util.Set<String> ROCK_DROPPERS = java.util.Set.of("geodude", "roggenrola");
    private static final ResourceLocation POKE_ROD_TEMPLATE = ResourceLocation.parse("cobblemon:pokerod_smithing_template");

    private RareDrops() {}

    public static void register() {
        CobblemonEvents.LOOT_DROPPED.subscribe(Priority.NORMAL, event -> {
            if (event.getEntity() instanceof PokemonEntity pokemon
                    && "magikarp".equals(pokemon.getPokemon().getSpecies().getResourceIdentifier().getPath())
                    && io.github.yanney.cobblemonskyblock.debug.ModRandom.get(pokemon.level()).nextFloat() * 100F < SkyblockConfig.get().magikarpRodTemplateChance) {
                ItemDropEntry entry = new ItemDropEntry();
                entry.setItem(POKE_ROD_TEMPLATE);
                event.getDrops().add(entry);
            }
            if (event.getEntity() instanceof PokemonEntity pokemon
                    && pokemon.level() instanceof net.minecraft.server.level.ServerLevel level
                    && io.github.yanney.cobblemonskyblock.spawning.SpawnBalance.isOneBlock(level)
                    && ROCK_DROPPERS.contains(pokemon.getPokemon().getSpecies().getResourceIdentifier().getPath())) {
                ItemDropEntry entry = new ItemDropEntry();
                entry.setItem(COBBLESTONE);
                entry.setQuantityRange(new kotlin.ranges.IntRange(1, 2));
                event.getDrops().add(entry);
            }
            return Unit.INSTANCE;
        });
    }
}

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
 * Magicarpe : petite chance de lâcher le modèle de forge de la Poké Canne (introuvable sinon, il vient des structures).
 */
public final class RareDrops {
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
            return Unit.INSTANCE;
        });
    }
}

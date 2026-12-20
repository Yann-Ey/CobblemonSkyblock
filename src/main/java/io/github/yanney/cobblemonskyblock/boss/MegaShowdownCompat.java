package io.github.yanney.cobblemonskyblock.boss;

import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Pont vers Mega Showdown (dépendance facultative). Cette classe n'est chargée que si le mod est présent :
 * ne l'appeler qu'après {@link #isLoaded()}.
 */
final class MegaShowdownCompat {
    private MegaShowdownCompat() {}

    static boolean isLoaded() {
        return FabricLoader.getInstance().isModLoaded("mega_showdown");
    }

    /** Méga-Évolution en plein combat (Rayquaza n'a pas besoin de Méga-Gemme ; retour à la normale en fin de combat). */
    static void megaEvolveInBattle(Pokemon pokemon, BattlePokemon battlePokemon) {
        MegaGimmick.megaEvolveInBattle(pokemon, battlePokemon);
    }
}

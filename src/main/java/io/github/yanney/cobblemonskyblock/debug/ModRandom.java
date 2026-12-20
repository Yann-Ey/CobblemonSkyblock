package io.github.yanney.cobblemonskyblock.debug;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Source de hasard du mod. Par défaut, le hasard normal du monde.
 * Avec {@code /oneblock debug seed <n>}, un hasard fixé : les tests deviennent rejouables à l'identique
 * (même plafond de niveau, mêmes défenseurs du portail, mêmes tirages de drops rares).
 * Règle : tout hasard de gameplay du mod passe par ici, jamais par {@code new Random()}.
 */
public final class ModRandom {
    private static RandomSource fixed;
    private static Long seed;

    private ModRandom() {}

    public static RandomSource get(Level level) {
        return fixed != null ? fixed : level.getRandom();
    }

    public static void setSeed(Long newSeed) {
        seed = newSeed;
        fixed = newSeed == null ? null : RandomSource.create(newSeed);
    }

    public static Long seed() {
        return seed;
    }
}

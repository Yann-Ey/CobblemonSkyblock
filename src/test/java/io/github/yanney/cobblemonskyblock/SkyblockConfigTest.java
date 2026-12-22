package io.github.yanney.cobblemonskyblock;

import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.debug.ModRandom;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vérifie que les réglages par défaut respectent les règles du jeu et de la vidéo. */
class SkyblockConfigTest {
    private final SkyblockConfig config = new SkyblockConfig();

    @Test
    void meteoriteBeamIsVisibleFromTheArrivalPlatform() {
        // Le jeu ne dessine plus un faisceau de balise au-delà de 256 blocs.
        double dx = config.meteoriteX;
        double dz = config.meteoriteZ;
        assertTrue(Math.sqrt(dx * dx + dz * dz) < 240, "météorite trop loin de la plateforme : faisceau invisible");
    }

    @Test
    void levelCapsRiseStageAfterStage() {
        int overworld = config.levelCaps.get("minecraft:overworld");
        int nether = config.levelCaps.get("minecraft:the_nether");
        assertTrue(overworld < nether, "le Nether doit permettre des niveaux plus hauts que l'Overworld");
        assertTrue(config.portalDefenderMinLevel >= nether, "les défenseurs du portail doivent être au-dessus du plafond du Nether");
    }

    @Test
    void speciesNamesAreLowercaseIds() {
        for (String name : config.keyPokemon) {
            assertEquals(name.toLowerCase(Locale.ROOT), name, "nom de Pokémon clé non normalisé : " + name);
        }
        for (String name : config.spacePokemon) {
            assertEquals(name.toLowerCase(Locale.ROOT), name, "nom de Pokémon de l'espace non normalisé : " + name);
        }
    }

    @Test
    void magikarpTemplateStaysRare() {
        assertTrue(config.magikarpRodTemplateChance > 0 && config.magikarpRodTemplateChance <= 10);
    }

    @Test
    void debugSeedMakesTheModRandomnessRepeatable() {
        ModRandom.setSeed(1234L);
        RandomSource first = ModRandom.get(null);
        int a = first.nextInt(1000);
        ModRandom.setSeed(1234L);
        int b = ModRandom.get(null).nextInt(1000);
        ModRandom.setSeed(null);
        assertEquals(a, b);
    }
}

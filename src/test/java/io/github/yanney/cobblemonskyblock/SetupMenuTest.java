package io.github.yanney.cobblemonskyblock;

import io.github.yanney.cobblemonskyblock.config.SetupMenu;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.network.SetupOption;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le menu lit et écrit vraiment chaque réglage, sans sortir de ses bornes. */
class SetupMenuTest {
    private static SetupOption option(SkyblockConfig config, String key) {
        return SetupMenu.options(config).stream().filter(o -> o.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void everyOptionIsWrittenToTheConfig() {
        for (SetupOption o : SetupMenu.options(new SkyblockConfig())) {
            SkyblockConfig config = new SkyblockConfig();
            int other = o.value() == o.max() ? o.min() : o.max();
            SetupMenu.apply(config, o.key(), other);
            assertEquals(other, option(config, o.key()).value(), "réglage sans effet : " + o.key());
        }
    }

    @Test
    void defaultsAreWithinBounds() {
        for (SetupOption o : SetupMenu.options(new SkyblockConfig())) {
            assertTrue(o.value() >= o.min() && o.value() <= o.max(), "valeur par défaut hors bornes : " + o.key());
        }
    }

    @Test
    void valuesFromTheClientAreClamped() {
        SkyblockConfig config = new SkyblockConfig();
        SetupMenu.apply(config, "defenders", 9999);
        assertEquals(20, config.portalDefenders);
        SetupMenu.apply(config, "inconnu", 3);
    }

    @Test
    void bossLevelKeepsTheOtherProperties() {
        SkyblockConfig config = new SkyblockConfig();
        config.rayquazaProperties = "rayquaza level=80 shiny=true";
        SetupMenu.apply(config, "rayquaza_level", 70);
        assertEquals("rayquaza level=70 shiny=true", config.rayquazaProperties);
    }

    @Test
    void anUntouchedOptionKeepsThePreciseValue() {
        SkyblockConfig config = new SkyblockConfig();
        config.magikarpRodTemplateChance = 2.4F;
        SetupMenu.apply(config, "rod_template", option(config, "rod_template").value());
        assertEquals(2.4F, config.magikarpRodTemplateChance);
    }
}

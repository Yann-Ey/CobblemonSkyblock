package io.github.yanney.cobblemonskyblock.boss;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Mega Showdown (dépendance facultative). Sans lui, Rayquaza ne méga-évolue pas : Cobblemon seul n'a pas
 * la forme Méga, et Showdown planterait en la cherchant.
 */
final class MegaShowdownCompat {
    private MegaShowdownCompat() {}

    static boolean isLoaded() {
        return FabricLoader.getInstance().isModLoaded("mega_showdown");
    }
}

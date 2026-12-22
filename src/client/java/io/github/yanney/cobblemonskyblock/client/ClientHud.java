package io.github.yanney.cobblemonskyblock.client;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ce que le client sait de l'aventure : le dernier affichage reçu, et s'il faut le montrer (touche H). */
final class ClientHud {
    static HudPayload hud = HudPayload.EMPTY;
    /** Ce fichier existe quand l'affichage est caché : le choix reste d'un lancement à l'autre. */
    private static final Path HIDDEN = FabricLoader.getInstance().getConfigDir().resolve("cobblemonskyblock-hud-cache");
    static boolean visible = !Files.exists(HIDDEN);

    private ClientHud() {}

    static void toggle() {
        visible = !visible;
        try {
            if (visible) {
                Files.deleteIfExists(HIDDEN);
            } else if (!Files.exists(HIDDEN)) {
                Files.createFile(HIDDEN);
            }
        } catch (IOException e) {
            CobblemonSkyblock.LOGGER.warn("Choix d'affichage du HUD non enregistré", e);
        }
    }

    static void disconnect() {
        hud = HudPayload.EMPTY;
        Scenes.clear();
        Notices.clear();
        PokeArt.clear();
    }
}

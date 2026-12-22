package io.github.yanney.cobblemonskyblock.display;

import io.github.yanney.cobblemonskyblock.boss.HeatranLair;
import io.github.yanney.cobblemonskyblock.boss.RayquazaBoss;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Barre de boss et repère dessinés par le mod chez le joueur. Un client sans le mod garde les barres de Minecraft
 * (voir {@link #drawnByClient}).
 */
public final class Hud {
    /** Dernier affichage envoyé à chaque joueur : on ne renvoie rien tant que rien ne change. */
    private static final Map<UUID, HudPayload> SENT = new HashMap<>();

    private Hud() {}

    /** À brancher après les boss et le portail, pour lire leur état à jour. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Hud::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SENT.remove(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENT.clear());
    }

    /** Vrai si le client de ce joueur dessine lui-même les barres : il ne faut pas lui ajouter celles de Minecraft. */
    public static boolean drawnByClient(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, HudPayload.TYPE);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!drawnByClient(player)) {
                continue;
            }
            HudPayload hud = of(player);
            if (!hud.equals(SENT.getOrDefault(player.getUUID(), HudPayload.EMPTY))) {
                SENT.put(player.getUUID(), hud);
                ServerPlayNetworking.send(player, hud);
            }
        }
    }

    /** Ce que ce joueur doit voir en ce moment. */
    public static HudPayload of(ServerPlayer player) {
        return new HudPayload(
                HeatranLair.bossSeenBy(player).or(() -> RayquazaBoss.bossSeenBy(player)).or(() -> Meteorite.bossSeenBy(player)),
                SpacePortal.defenseSeenBy(player), Meteorite.markerFor(player));
    }
}

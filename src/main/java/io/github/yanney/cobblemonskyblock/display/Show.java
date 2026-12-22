package io.github.yanney.cobblemonskyblock.display;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.network.NoticePayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload.Mon;
import io.github.yanney.cobblemonskyblock.network.ScenePayload.Side;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Tout ce que l'aventure montre aux joueurs : enseignes, entrée des boss, Panthéon et notifications.
 * Un client sans le mod reçoit à la place le message de chat ({@code message.cobblemonskyblock.*}).
 */
public final class Show {
    private Show() {}

    private static Component text(String kind, String key) {
        return Component.translatable(kind + "." + CobblemonSkyblock.MOD_ID + "." + key);
    }

    /** Enseigne qui tombe du haut de l'écran : textes {@code sign.*.<clé>} et {@code sign.*.<clé>.sub}. */
    public static void sign(ServerPlayer to, String key) {
        send(to, new ScenePayload(ScenePayload.SIGN, text("sign", key), text("sign", key + ".sub"), List.of(), List.of()), key);
    }

    /** Entrée d'un boss, aux couleurs de {@code color}. */
    public static void boss(ServerPlayer to, Pokemon pokemon, int color, String key) {
        Component name = pokemon.getSpecies().getTranslatedName().copy().withColor(color);
        send(to, new ScenePayload(ScenePayload.BOSS, name, Component.empty(), List.of(), List.of(mon(pokemon))), key);
    }

    /** Panthéon : le joueur qui a capturé Deoxys et son équipe, montré à tout le monde. */
    public static void hall(ServerPlayer winner) {
        List<ServerPlayer> players = winner.getServer().getPlayerList().getPlayers();
        List<Side> sides = new ArrayList<>();
        sides.add(side(winner));
        for (ServerPlayer p : players) {
            if (p != winner && !p.isSpectator()) {
                sides.add(side(p));
            }
        }
        List<Mon> team = new ArrayList<>();
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(winner)) {
            team.add(mon(pokemon));
        }
        Component title = Component.translatable("scene.cobblemonskyblock.hall", winner.getGameProfile().getName());
        ScenePayload scene = new ScenePayload(ScenePayload.HALL, title, Component.empty(), sides, team);
        for (ServerPlayer p : players) {
            send(p, scene, "hall");
        }
    }

    /** Petite notification : l'image d'un objet et le texte {@code notice.*.<clé>}. */
    public static void notice(ServerPlayer to, Item icon, String key) {
        if (ServerPlayNetworking.canSend(to, NoticePayload.TYPE)) {
            ServerPlayNetworking.send(to, new NoticePayload(new ItemStack(icon), text("notice", key)));
        } else {
            to.sendSystemMessage(text("message", key));
        }
    }

    private static void send(ServerPlayer to, ScenePayload scene, String key) {
        if (ServerPlayNetworking.canSend(to, ScenePayload.TYPE)) {
            ServerPlayNetworking.send(to, scene);
        } else {
            to.sendSystemMessage(text("message", key));
        }
    }

    private static Side side(ServerPlayer p) {
        var stats = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(p).getAdvancementData();
        int day = (int) (p.getServer().overworld().getDayTime() / 24000) + 1;
        return new Side(p.getGameProfile().getName(), day, stats.getTotalCaptureCount(), stats.getTotalBattleVictoryCount());
    }

    /** Un Pokémon à dessiner ; une forme spéciale (Méga…) n'a pas d'image à son numéro de Pokédex. */
    public static Mon mon(Pokemon pokemon) {
        boolean normal = pokemon.getForm().getName().equals(pokemon.getSpecies().getStandardForm().getName());
        return new Mon(pokemon.getSpecies().getTranslatedName(), pokemon.getSpecies().getResourceIdentifier(),
                normal ? pokemon.getSpecies().getNationalPokedexNumber() : 0, List.copyOf(pokemon.getAspects()), pokemon.getLevel());
    }
}

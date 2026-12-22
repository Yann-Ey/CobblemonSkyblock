package io.github.yanney.cobblemonskyblock.player;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.world.VoidChunkGenerator;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Donne le kit de départ (par défaut 10 Poké Balls) à la première connexion de chaque joueur.
 *
 * <p>Le kit n'est donné qu'une fois par joueur et par monde : on marque le joueur avec un tag
 * de scoreboard ({@link #KIT_TAG}), sauvegardé avec lui. Le starter n'est pas donné ici :
 * Cobblemon ouvre déjà son écran de choix du starter à la première connexion.</p>
 */
public final class StarterKit {

    /** Tag posé sur le joueur une fois le kit reçu. */
    private static final String KIT_TAG = CobblemonSkyblock.MOD_ID + ".kit_recu";

    private StarterKit() {
    }

    /** Branche l'événement de connexion d'un joueur. */
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> giveIfNeeded(handler.getPlayer()));
    }

    private static void giveIfNeeded(ServerPlayer player) {
        // Seulement dans un monde One Block : on ne touche jamais aux mondes normaux.
        if (!(player.serverLevel().getServer().overworld().getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return;
        }
        if (player.getTags().contains(KIT_TAG)) {
            return;
        }
        for (String entry : SkyblockConfig.get().starterKit) {
            ItemStack stack = parse(entry);
            if (stack.isEmpty()) {
                continue;
            }
            // Si l'inventaire est plein (ne devrait pas arriver au départ), l'objet tombe aux pieds du joueur.
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.addTag(KIT_TAG);
    }

    /**
     * Lit une ligne de kit au format {@code "identifiant quantité"} (la quantité est facultative).
     *
     * @param entry ligne de la config
     * @return l'objet, ou une pile vide si la ligne est fausse
     */
    static ItemStack parse(String entry) {
        String[] parts = entry.trim().split("\\s+");
        ResourceLocation id = ResourceLocation.tryParse(parts[0]);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            CobblemonSkyblock.LOGGER.warn("Objet inconnu dans le kit de départ : {}", entry);
            return ItemStack.EMPTY;
        }
        int count = 1;
        if (parts.length > 1) {
            try {
                count = Math.max(1, Integer.parseInt(parts[1]));
            } catch (NumberFormatException e) {
                CobblemonSkyblock.LOGGER.warn("Quantité illisible dans le kit de départ : {}", entry);
            }
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return new ItemStack(item, count);
    }
}

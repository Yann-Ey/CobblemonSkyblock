package io.github.yanney.cobblemonskyblock.config;

import io.github.yanney.cobblemonskyblock.command.OneBlockCommand;
import io.github.yanney.cobblemonskyblock.network.OpenSetupPayload;
import io.github.yanney.cobblemonskyblock.network.SaveSetupPayload;
import io.github.yanney.cobblemonskyblock.network.SetupOption;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.github.yanney.cobblemonskyblock.network.SetupOption.BOOL;
import static io.github.yanney.cobblemonskyblock.network.SetupOption.NUMBER;
import static io.github.yanney.cobblemonskyblock.network.SetupOption.PERCENT;
import static io.github.yanney.cobblemonskyblock.network.SetupOption.SECONDS;

/** Menu {@code /oneblock menu} : les réglages modifiables au clic, lus et écrits dans la config. */
public final class SetupMenu {
    private static final String OVERWORLD = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private static final Pattern LEVEL = Pattern.compile("\\blevel=(\\d+)");
    private static final int TICKS = 20;

    private SetupMenu() {}

    public static List<SetupOption> options(SkyblockConfig c) {
        List<SetupOption> o = new ArrayList<>();
        o.add(new SetupOption("any_biome", "island", "minecraft:grass_block", BOOL, c.anyBiomeSpawning ? 1 : 0, 0, 1, 1));
        o.add(new SetupOption("biome_shuffle", "island", "minecraft:clock", SECONDS, c.biomeShuffleTicks / TICKS, 5, 120, 5));
        o.add(new SetupOption("key_pokemon", "island", "cobblemon:poke_ball", PERCENT, Math.round(c.keyPokemonWeightMultiplier * 100), 100, 500, 50));
        o.add(new SetupOption("overworld_cap", "island", "minecraft:experience_bottle", NUMBER, c.levelCaps.getOrDefault(OVERWORLD, 0), 0, 100, 5));
        o.add(new SetupOption("squatter", "island", "minecraft:feather", SECONDS, c.squatterDespawnSeconds, 0, 600, 30));
        o.add(new SetupOption("rod_template", "island", "minecraft:fishing_rod", PERCENT, Math.round(c.magikarpRodTemplateChance), 0, 100, 5));

        o.add(new SetupOption("nether_cap", "nether", "minecraft:experience_bottle", NUMBER, c.levelCaps.getOrDefault(NETHER, 0), 0, 100, 5));
        o.add(new SetupOption("heatran_eyes", "nether", "minecraft:ender_eye", NUMBER, c.heatranEnderEyes, 0, 16, 1));
        o.add(new SetupOption("heatran_level", "nether", "minecraft:magma_block", NUMBER, level(c.heatranProperties), 1, 100, 5));
        o.add(new SetupOption("heatran_wait", "nether", "minecraft:lava_bucket", SECONDS, c.heatranEmergeTicks / TICKS, 1, 60, 1));

        o.add(new SetupOption("defenders", "portal", "minecraft:shield", NUMBER, c.portalDefenders, 1, 20, 1));
        o.add(new SetupOption("defender_min", "portal", "minecraft:iron_sword", NUMBER, c.portalDefenderMinLevel, 1, 100, 5));
        o.add(new SetupOption("defender_max", "portal", "minecraft:diamond_sword", NUMBER, c.portalDefenderMaxLevel, 1, 100, 5));

        o.add(new SetupOption("rayquaza_level", "space", "minecraft:dragon_breath", NUMBER, level(c.rayquazaProperties), 1, 100, 5));
        o.add(new SetupOption("rayquaza_wait", "space", "minecraft:clock", SECONDS, c.rayquazaDelayTicks / TICKS, 1, 120, 5));
        o.add(new SetupOption("deoxys_level", "space", "minecraft:amethyst_shard", NUMBER, level(c.deoxysProperties), 1, 100, 5));
        return o;
    }

    /** Applique une valeur venue du menu, bornée par la définition du réglage. */
    public static void apply(SkyblockConfig c, String key, int value) {
        SetupOption option = options(c).stream().filter(o -> o.key().equals(key)).findFirst().orElse(null);
        // Un réglage intact n'est pas réécrit : le menu arrondit certaines valeurs du fichier (ticks, décimales).
        if (option == null || option.value() == value) {
            return;
        }
        int v = option.withValue(value).value();
        switch (key) {
            case "any_biome" -> c.anyBiomeSpawning = v != 0;
            case "biome_shuffle" -> c.biomeShuffleTicks = v * TICKS;
            case "key_pokemon" -> c.keyPokemonWeightMultiplier = v / 100F;
            case "overworld_cap" -> c.levelCaps.put(OVERWORLD, v);
            case "squatter" -> c.squatterDespawnSeconds = v;
            case "rod_template" -> c.magikarpRodTemplateChance = v;
            case "nether_cap" -> c.levelCaps.put(NETHER, v);
            case "heatran_eyes" -> c.heatranEnderEyes = v;
            case "heatran_level" -> c.heatranProperties = withLevel(c.heatranProperties, v);
            case "heatran_wait" -> c.heatranEmergeTicks = v * TICKS;
            case "defenders" -> c.portalDefenders = v;
            case "defender_min" -> c.portalDefenderMinLevel = v;
            case "defender_max" -> c.portalDefenderMaxLevel = v;
            case "rayquaza_level" -> c.rayquazaProperties = withLevel(c.rayquazaProperties, v);
            case "rayquaza_wait" -> c.rayquazaDelayTicks = v * TICKS;
            case "deoxys_level" -> c.deoxysProperties = withLevel(c.deoxysProperties, v);
            default -> throw new IllegalStateException("Réglage du menu sans effet : " + key);
        }
    }

    /** Niveau écrit dans des propriétés Cobblemon comme « heatran level=50 ». */
    private static int level(String properties) {
        Matcher m = LEVEL.matcher(properties);
        return m.find() ? Integer.parseInt(m.group(1)) : 1;
    }

    private static String withLevel(String properties, int level) {
        Matcher m = LEVEL.matcher(properties);
        return m.find() ? m.replaceFirst("level=" + level) : properties + " level=" + level;
    }

    /** Ouvre le menu ; faux si le client de ce joueur n'a pas le mod. */
    public static boolean open(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, OpenSetupPayload.TYPE)) {
            return false;
        }
        List<String> names = player.getServer().getPlayerList().getPlayers().stream().map(p -> p.getGameProfile().getName()).toList();
        ServerPlayNetworking.send(player, new OpenSetupPayload(options(SkyblockConfig.get()), names));
        return true;
    }

    /** Réception du menu, réservée aux opérateurs. */
    public static void receive(ServerPlayer player, SaveSetupPayload payload) {
        if (!player.hasPermissions(2)) {
            return;
        }
        int n = Math.min(payload.keys().size(), payload.values().size());
        for (int i = 0; i < n; i++) {
            apply(SkyblockConfig.get(), payload.keys().get(i), payload.values().get(i));
        }
        SkyblockConfig.save();
        switch (payload.action()) {
            case SaveSetupPayload.CHECK -> OneBlockCommand.preflight(player.createCommandSourceStack());
            case SaveSetupPayload.BACKUP -> OneBlockCommand.backup(player.createCommandSourceStack());
            default -> { }
        }
    }
}

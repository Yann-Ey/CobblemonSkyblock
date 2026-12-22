package io.github.yanney.cobblemonskyblock.command;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.yanney.cobblemonskyblock.config.SetupMenu;
import io.github.yanney.cobblemonskyblock.debug.ModRandom;
import io.github.yanney.cobblemonskyblock.debug.Preflight;
import io.github.yanney.cobblemonskyblock.debug.WorldBackup;
import io.github.yanney.cobblemonskyblock.display.Show;
import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.temple.TemplePlacer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Function;

/**
 * Commandes opérateur de préparation, de test et de tournage :
 * <ul>
 *   <li>{@code /oneblock menu} : réglages au clic, vérifications et copie de secours ;</li>
 *   <li>{@code /oneblock temple} et {@code /oneblock temple tp} : pré-génération du temple avant la vidéo ;</li>
 *   <li>{@code /oneblock temple portail} : replace le portail dans la plus grande salle du temple ;</li>
 *   <li>{@code /oneblock portail} : pose un portail de l'Espace devant soi (test, Overworld seulement) ;</li>
 *   <li>{@code /oneblock faisceau} : allume le faisceau de la météorite ;</li>
 *   <li>{@code /oneblock preflight} : vérifications avant d'appuyer sur « enregistrer » ;</li>
 *   <li>{@code /oneblock sauvegarde} : copie de secours du monde avant un moment clé ;</li>
 *   <li>{@code /oneblock debug seed <n>|off} : hasard du mod fixé, pour rejouer un test à l'identique ;</li>
 *   <li>{@code /oneblock debug declencher heatran|defense|ouvrir|rayquaza|deoxys|pantheon} : déclenche un événement (test, plan de secours).</li>
 * </ul>
 */
public final class OneBlockCommand {
    private OneBlockCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                Commands.literal("oneblock").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("menu").executes(ctx -> SetupMenu.open(ctx.getSource().getPlayerOrException())
                                ? 1 : fail(ctx, "command.cobblemonskyblock.no_client")))
                        .then(Commands.literal("temple")
                                .executes(ctx -> {
                                    Component message = TemplePlacer.forceBuild(ctx.getSource().getServer().overworld());
                                    ctx.getSource().sendSuccess(() -> message, true);
                                    return 1;
                                })
                                .then(Commands.literal("portail").executes(ctx -> {
                                    BlockPos at = TemplePlacer.relocatePortal(ctx.getSource().getServer().overworld());
                                    if (at == null) {
                                        return fail(ctx, "command.cobblemonskyblock.no_hall");
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable(
                                            "command.cobblemonskyblock.portal_moved", at.getX(), at.getY(), at.getZ()), true);
                                    return 1;
                                }))
                                .then(Commands.literal("tp").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ServerLevel overworld = ctx.getSource().getServer().overworld();
                                    BlockPos center = TemplePlacer.center(overworld);
                                    if (center == null) {
                                        return fail(ctx, "command.cobblemonskyblock.no_temple");
                                    }
                                    // À côté du portail s'il existe (dans une salle du temple), sinon au-dessus du temple.
                                    BlockPos portal = SpacePortal.portalCenter(overworld);
                                    if (portal != null) {
                                        player.teleportTo(overworld, portal.getX() + 0.5, portal.getY(), portal.getZ() + 3.5,
                                                180F, 20F);
                                    } else {
                                        player.teleportTo(overworld, center.getX() + 0.5, center.getY() + 100, center.getZ() + 0.5,
                                                player.getYRot(), 90F);
                                    }
                                    return 1;
                                })))
                        .then(Commands.literal("portail").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            // Dans une autre dimension, la position du joueur écraserait des blocs au hasard dans l'Overworld.
                            if (player.level().dimension() != Level.OVERWORLD) {
                                return fail(ctx, "command.cobblemonskyblock.overworld_only");
                            }
                            SpacePortal.build(ctx.getSource().getServer().overworld(), player.blockPosition().offset(0, 0, 4));
                            return ok(ctx, "command.cobblemonskyblock.portal_built");
                        }))
                        .then(Commands.literal("faisceau").executes(ctx -> withSpace(ctx, space -> {
                            Meteorite.activateBeam(space);
                            return ok(ctx, "command.cobblemonskyblock.beam_on");
                        })))
                        .then(Commands.literal("preflight").executes(ctx -> preflight(ctx.getSource())))
                        .then(Commands.literal("sauvegarde").executes(ctx -> backup(ctx.getSource())))
                        .then(Commands.literal("debug")
                                .then(Commands.literal("seed")
                                        .then(Commands.literal("off").executes(ctx -> {
                                            ModRandom.setSeed(null);
                                            return ok(ctx, "command.cobblemonskyblock.seed_off");
                                        }))
                                        .then(Commands.argument("valeur", LongArgumentType.longArg()).executes(ctx -> {
                                            long seed = LongArgumentType.getLong(ctx, "valeur");
                                            ModRandom.setSeed(seed);
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.cobblemonskyblock.seed_set", seed), true);
                                            return 1;
                                        })))
                                .then(Commands.literal("declencher")
                                        .then(Commands.literal("defense").executes(ctx ->
                                                SpacePortal.forceDefense(ctx.getSource().getServer().overworld())
                                                        ? ok(ctx, "command.cobblemonskyblock.triggered")
                                                        : fail(ctx, "command.cobblemonskyblock.trigger_impossible")))
                                        .then(Commands.literal("ouvrir").executes(ctx ->
                                                SpacePortal.forceOpen(ctx.getSource().getServer().overworld())
                                                        ? ok(ctx, "command.cobblemonskyblock.triggered")
                                                        : fail(ctx, "command.cobblemonskyblock.trigger_impossible")))
                                        .then(Commands.literal("heatran").executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            if (player.level().dimension() != Level.NETHER) {
                                                return fail(ctx, "command.cobblemonskyblock.nether_only");
                                            }
                                            ServerLevel nether = (ServerLevel) player.level();
                                            BlockPos pool = io.github.yanney.cobblemonskyblock.boss.HeatranLair.digPool(nether, player);
                                            return io.github.yanney.cobblemonskyblock.boss.HeatranLair.start(nether, pool)
                                                    ? ok(ctx, "command.cobblemonskyblock.triggered")
                                                    : fail(ctx, "command.cobblemonskyblock.trigger_impossible");
                                        }))
                                        .then(Commands.literal("rayquaza").executes(ctx -> withSpace(ctx, space ->
                                                io.github.yanney.cobblemonskyblock.boss.RayquazaBoss.forceAppear(space)
                                                        ? ok(ctx, "command.cobblemonskyblock.triggered")
                                                        : fail(ctx, "command.cobblemonskyblock.trigger_impossible"))))
                                        .then(Commands.literal("deoxys").executes(ctx -> withSpace(ctx, space ->
                                                Meteorite.forceDeoxys(space)
                                                        ? ok(ctx, "command.cobblemonskyblock.triggered")
                                                        : fail(ctx, "command.cobblemonskyblock.trigger_impossible"))))
                                        .then(Commands.literal("pantheon").executes(ctx -> {
                                            Show.hall(ctx.getSource().getPlayerOrException());
                                            return ok(ctx, "command.cobblemonskyblock.triggered");
                                        }))))));
    }

    /** Vérifications avant tournage, aussi lancées depuis le menu. */
    public static int preflight(CommandSourceStack source) {
        List<Preflight.Check> checks = Preflight.run(source.getServer());
        boolean allOk = true;
        for (Preflight.Check check : checks) {
            allOk &= check.ok();
            Component line = Component.literal(check.ok() ? "✔ " : "✘ ")
                    .withStyle(check.ok() ? ChatFormatting.GREEN : ChatFormatting.RED)
                    .append(check.label().copy().withStyle(ChatFormatting.WHITE));
            source.sendSuccess(() -> line, false);
        }
        Component summary = Component.translatable(allOk ? "preflight.cobblemonskyblock.ready" : "preflight.cobblemonskyblock.not_ready")
                .withStyle(allOk ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD);
        source.sendSuccess(() -> summary, false);
        return allOk ? 1 : 0;
    }

    /** Copie de secours du monde, aussi lancée depuis le menu. */
    public static int backup(CommandSourceStack source) {
        if (!WorldBackup.start(source.getServer(), message -> source.sendSuccess(() -> message, true))) {
            source.sendFailure(Component.translatable("command.cobblemonskyblock.backup_running"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.cobblemonskyblock.backup_started"), true);
        return 1;
    }

    private static int withSpace(CommandContext<CommandSourceStack> ctx, Function<ServerLevel, Integer> action) {
        ServerLevel space = ctx.getSource().getServer().getLevel(SpacePortal.SPACE);
        if (space == null) {
            return fail(ctx, "command.cobblemonskyblock.no_space");
        }
        return action.apply(space);
    }

    private static int ok(CommandContext<CommandSourceStack> ctx, String key) {
        ctx.getSource().sendSuccess(() -> Component.translatable(key), true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String key) {
        ctx.getSource().sendFailure(Component.translatable(key));
        return 0;
    }
}

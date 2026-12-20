package io.github.yanney.cobblemonskyblock.command;

import io.github.yanney.cobblemonskyblock.space.Meteorite;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.temple.TemplePlacer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Commandes de préparation (opérateur) :
 * <ul>
 *   <li>{@code /oneblock temple} : pré-génère le temple avant de lancer la vidéo ;</li>
 *   <li>{@code /oneblock temple tp} : téléporte au-dessus du temple (pour vérifier) ;</li>
 *   <li>{@code /oneblock portail} : pose un portail de l'Espace devant soi (test, Overworld) ;</li>
 *   <li>{@code /oneblock faisceau} : allume le faisceau de la météorite (normalement après Méga-Rayquaza).</li>
 * </ul>
 */
public final class OneBlockCommand {
    private OneBlockCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                Commands.literal("oneblock").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("temple")
                                .executes(ctx -> {
                                    ServerLevel overworld = ctx.getSource().getServer().overworld();
                                    String message = TemplePlacer.forceBuild(overworld);
                                    ctx.getSource().sendSuccess(() -> Component.literal(message), true);
                                    return 1;
                                })
                                .then(Commands.literal("tp").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ServerLevel overworld = ctx.getSource().getServer().overworld();
                                    BlockPos center = TemplePlacer.center(overworld);
                                    if (center == null) {
                                        ctx.getSource().sendFailure(Component.literal("Pas de temple dans ce monde."));
                                        return 0;
                                    }
                                    player.teleportTo(overworld, center.getX() + 0.5, center.getY() + 100, center.getZ() + 0.5,
                                            player.getYRot(), 90F);
                                    return 1;
                                })))
                        .then(Commands.literal("portail").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            SpacePortal.build(ctx.getSource().getServer().overworld(), player.blockPosition().offset(0, 0, 4));
                            ctx.getSource().sendSuccess(() -> Component.literal("Portail de l'Espace posé devant toi (test)."), true);
                            return 1;
                        }))
                        .then(Commands.literal("faisceau").executes(ctx -> {
                            ServerLevel space = ctx.getSource().getServer().getLevel(SpacePortal.SPACE);
                            if (space == null) {
                                ctx.getSource().sendFailure(Component.literal("Pas de dimension Espace dans ce monde."));
                                return 0;
                            }
                            Meteorite.activateBeam(space);
                            ctx.getSource().sendSuccess(() -> Component.literal("Faisceau de la météorite allumé."), true);
                            return 1;
                        }))));
    }
}

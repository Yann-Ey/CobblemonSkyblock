package io.github.yanney.cobblemonskyblock.debug;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * {@code /oneblock sauvegarde} : copie de secours du monde avant un moment clé du tournage (boss, portail…).
 * Le monde est enregistré, l'écriture sur disque est suspendue le temps de la copie (faite hors du fil du jeu,
 * donc sans gel), puis reprend.
 */
public final class WorldBackup {
    private static volatile boolean running;

    private WorldBackup() {}

    public static boolean start(MinecraftServer server, Consumer<Component> feedback) {
        if (running) {
            return false;
        }
        running = true;
        server.saveEverything(true, true, true);
        for (ServerLevel level : server.getAllLevels()) {
            level.noSave = true;
        }
        Path world = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        Path target = server.getServerDirectory().resolve("backups").resolve("oneblock-" + stamp);
        Thread thread = new Thread(() -> {
            Component result;
            try {
                List<Path> missed = copy(world, target);
                result = missed.isEmpty()
                        ? Component.translatable("command.cobblemonskyblock.backup_done", target.toString())
                        : Component.translatable("command.cobblemonskyblock.backup_incomplete", missed.size(), target.toString());
            } catch (IOException e) {
                CobblemonSkyblock.LOGGER.error("Sauvegarde de secours impossible", e);
                result = Component.translatable("command.cobblemonskyblock.backup_failed", e.getMessage());
            }
            Component message = result;
            server.execute(() -> {
                for (ServerLevel level : server.getAllLevels()) {
                    level.noSave = false;
                }
                running = false;
                feedback.accept(message);
            });
        }, "OneBlock-Backup");
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    /**
     * Copie le monde. Un fichier illisible (verrouillé par un autre mod) n'arrête pas la copie du reste.
     *
     * @return les fichiers qui n'ont pas pu être copiés, relatifs au monde
     */
    static List<Path> copy(Path source, Path target) throws IOException {
        List<Path> missed = new ArrayList<>();
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (isCopied(file.getFileName().toString())) {
                    Path relative = source.relativize(file);
                    try {
                        Files.copy(file, target.resolve(relative.toString()));
                    } catch (IOException e) {
                        CobblemonSkyblock.LOGGER.error("Fichier absent de la sauvegarde de secours : {}", relative, e);
                        missed.add(relative);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return missed;
    }

    /**
     * Distant Horizons garde sa base ouverte pendant la partie et Windows en refuse la lecture. Elle ne contient
     * que le décor lointain, qu'il recalcule tout seul.
     */
    private static boolean isCopied(String fileName) {
        return !fileName.equals("session.lock") && !fileName.startsWith("DistantHorizons.sqlite");
    }
}

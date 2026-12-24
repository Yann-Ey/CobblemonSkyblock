package io.github.yanney.cobblemonskyblock.debug;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La copie de secours : complète sans les fichiers que le jeu garde ouverts, et jamais arrêtée par un seul fichier. */
class WorldBackupTest {
    @TempDir
    Path folder;

    @Test
    void copiesTheWorldWithoutTheFilesKeptOpen() throws IOException {
        Path world = world("level.dat", "session.lock", "region/r.0.0.mca",
                "data/DistantHorizons.sqlite", "data/DistantHorizons.sqlite-shm", "data/DistantHorizons.sqlite-wal");
        Path target = folder.resolve("backup");

        assertEquals(List.of(), WorldBackup.copy(world, target));
        assertEquals("region/r.0.0.mca", Files.readString(target.resolve("region/r.0.0.mca")));
        assertTrue(Files.exists(target.resolve("level.dat")));
        assertFalse(Files.exists(target.resolve("session.lock")));
        assertFalse(Files.exists(target.resolve("data/DistantHorizons.sqlite")));
        assertFalse(Files.exists(target.resolve("data/DistantHorizons.sqlite-shm")));
    }

    @Test
    void reportsAFileThatCannotBeCopiedAndKeepsGoing() throws IOException {
        Path world = world("a.dat", "b.dat", "c.dat");
        Path target = folder.resolve("backup");
        // Une copie refusée, comme pour un fichier verrouillé : la destination existe déjà.
        Files.createDirectories(target);
        Files.writeString(target.resolve("b.dat"), "ancien");

        assertEquals(List.of(Path.of("b.dat")), WorldBackup.copy(world, target));
        assertTrue(Files.exists(target.resolve("a.dat")));
        assertTrue(Files.exists(target.resolve("c.dat")));
    }

    private Path world(String... files) throws IOException {
        Path world = folder.resolve("world");
        for (String file : files) {
            Path path = world.resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, file);
        }
        return world;
    }
}

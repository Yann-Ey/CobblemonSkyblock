package io.github.yanney.cobblemonskyblock.client;

import io.github.yanney.cobblemonskyblock.network.NoticePayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Set;
import java.util.function.BiConsumer;

/** Annonce les grands moments de l'aventure au mod B-roll, qui les marque pour le montage. Sans lui, il ne se passe rien. */
final class BrollMarks {
    /** Le B-roll marque déjà chaque changement de dimension, et l'apparition de chaque légendaire (donc les trois boss). */
    private static final Set<String> KNOWN = Set.of("sign.cobblemonskyblock.nether", "sign.cobblemonskyblock.space");

    private BrollMarks() {}

    static void scene(ScenePayload scene) {
        if (scene.kind() != ScenePayload.BOSS && !KNOWN.contains(key(scene.title()))) mark(scene.title(), true);
    }

    static void notice(NoticePayload notice) {
        // La lave qui bouillonne annonce Heatran ; le cristal scellé n'est qu'un refus, répété à chaque coup.
        if (key(notice.text()).equals("notice.cobblemonskyblock.heatran_rumble")) mark(notice.text(), false);
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    @SuppressWarnings("unchecked")
    private static void mark(Component name, boolean big) {
        if (FabricLoader.getInstance().getObjectShare().get("brollstudio:moment") instanceof BiConsumer<?, ?> moment) {
            ((BiConsumer<String, Boolean>) moment).accept(name.getString(), big);
        }
    }
}

package io.github.yanney.cobblemonskyblock.client;

import io.github.yanney.cobblemonskyblock.network.NoticePayload;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Petites notifications à droite de l'écran : l'image d'un objet, deux ou trois mots, aucun cadre. */
final class Notices {
    private static final int MAX = 4, SLIDE_MS = 200, LIFE_MS = 5000;

    /** Le temps compte à partir du premier affichage : une notification reçue pendant une scène ou un combat attend la fin. */
    private static final class Shown {
        final NoticePayload notice;
        long since;

        Shown(NoticePayload notice) {
            this.notice = notice;
        }
    }

    private static final List<Shown> SHOWN = new ArrayList<>();

    /** Place prise à l'écran par les notifications de cette image. */
    private static int edge, top, bottom;

    private Notices() {}

    /** Hauteur où dessiner un repère de {@code height} pixels sans passer sur les notifications. */
    static int below(int right, int y, int height) {
        return !SHOWN.isEmpty() && right > edge && y < bottom && y + height > top ? bottom : y;
    }

    static void add(NoticePayload notice) {
        // Le même message répété (un cristal qu'on tape encore) ne s'empile pas.
        SHOWN.removeIf(s -> s.notice.text().equals(notice.text()));
        SHOWN.add(new Shown(notice));
        if (SHOWN.size() > MAX) SHOWN.remove(0);
    }

    static void clear() {
        SHOWN.clear();
    }

    static void render(GuiGraphics g, Font font) {
        long now = Util.getMillis();
        for (Shown s : SHOWN) if (s.since == 0) s.since = now;
        SHOWN.removeIf(s -> now - s.since > LIFE_MS);
        int y = g.guiHeight() * 18 / 100;
        top = y - 4;
        edge = g.guiWidth();
        for (Shown s : SHOWN) {
            long age = now - s.since, left = LIFE_MS - age;
            float in = Math.min(1, Math.min(age, left) / (float) SLIDE_MS);
            String text = s.notice.text().getString();
            var color = s.notice.text().getStyle().getColor();
            int width = font.width(text) + 28;
            int x = g.guiWidth() - 6 - font.width(text) + Math.round((1 - in) * width);
            FairGui.text(g, font, text, x, y, color == null ? FairGui.CREAM : 0xFF000000 | color.getValue());
            g.renderItem(s.notice.icon(), x - 20, y - 4);
            edge = Math.min(edge, x - 24);
            y += 17;
        }
        bottom = y;
    }
}

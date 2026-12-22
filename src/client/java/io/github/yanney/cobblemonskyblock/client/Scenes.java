package io.github.yanney.cobblemonskyblock.client;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.client.CobblemonClient;
import io.github.yanney.cobblemonskyblock.client.FairGui.Sprite;
import io.github.yanney.cobblemonskyblock.network.ScenePayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload.Mon;
import io.github.yanney.cobblemonskyblock.network.ScenePayload.Side;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Random;

/**
 * Les grands moments, dessinés par-dessus le jeu : entrée d'un boss, Panthéon de fin,
 * et l'enseigne en bois des autres annonces. Les temps sont en images, à {@value #FPS} par seconde.
 */
final class Scenes {
    private static final int FPS = 24;
    private static final int BOSS_END = 96, HALL_END = 216, SIGN_END = 76;
    /** Le Panthéon attend la fin de l'interface de combat, mais pas éternellement. */
    private static final long MAX_WAIT_MS = 15000;

    private static final int GOLD_LIGHT = 0xFFFFF3C4, GOLD = 0xFFFFC83D, GOLD_LINE = 0xFFFFD45A, WHITE = 0xFFFFFFFF;
    private static final int[] CONFETTI = {0xFFFFD45A, 0xFFE24A3C, 0xFF3F8FE0, 0xFF58B84C, 0xFFF08AC0};
    /** Places de l'équipe au Panthéon : décalage depuis le centre, puis hauteur des pieds. */
    private static final int[][] TEAM = {{-170, 186}, {-238, 252}, {-124, 276}, {170, 186}, {238, 252}, {124, 276}};

    private static ScenePayload scene, sign;
    /** Heure de début, 0 tant que la scène attend. */
    private static long sceneStart, sceneReceived, signStart;
    private static int lastFrame;

    private Scenes() {}

    static void play(ScenePayload payload) {
        if (payload.kind() == ScenePayload.SIGN) {
            sign = payload;
            signStart = 0;
            return;
        }
        // En plein combat, une entrée de boss cacherait l'interface : la barre de boss suffit.
        if (payload.kind() == ScenePayload.BOSS && CobblemonClient.INSTANCE.getBattle() != null) return;
        scene = payload;
        sceneStart = 0;
        sceneReceived = Util.getMillis();
        lastFrame = -1;
    }

    static void clear() {
        scene = null;
        sign = null;
    }

    /** Une scène occupe tout l'écran. */
    static boolean playing() {
        return scene != null && sceneStart != 0;
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        // Pendant l'écran de chargement d'une dimension, on attend : sinon l'annonce passerait derrière.
        if (mc.player == null || mc.screen instanceof ReceivingLevelScreen) return;
        long now = Util.getMillis();
        if (scene != null && sceneStart == 0 && ready(now)) sceneStart = now;
        if (playing()) {
            float f = (now - sceneStart) * FPS / 1000f;
            if (f >= end(scene.kind())) scene = null;
            else if (!mc.options.hideGui) renderScene(g, mc, f);
            return;
        }
        if (sign != null) {
            if (signStart == 0) signStart = now;
            float f = (now - signStart) * FPS / 1000f;
            if (f >= SIGN_END) sign = null;
            else if (!mc.options.hideGui) renderSign(g, mc.font, f);
        }
    }

    private static boolean ready(long now) {
        if (scene.kind() != ScenePayload.HALL || now - sceneReceived > MAX_WAIT_MS) return true;
        return CobblemonClient.INSTANCE.getBattle() == null && now - sceneReceived > 1500;
    }

    private static int end(int kind) {
        return kind == ScenePayload.BOSS ? BOSS_END : HALL_END;
    }

    private static void renderScene(GuiGraphics g, Minecraft mc, float f) {
        int frame = (int) f;
        Stage st = new Stage(g);
        switch (scene.kind()) {
            case ScenePayload.BOSS -> boss(st, mc, f, frame);
            default -> hall(st, mc, f, frame);
        }
        st.close();
        lastFrame = frame;
    }

    /** Vrai une seule fois, quand la scène dépasse cette image. */
    private static boolean cue(int at, int frame) {
        return lastFrame < at && frame >= at;
    }

    private static void sound(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static float ease(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    /** Comme {@link #ease}, en dépassant un peu l'arrivée. */
    static float overshoot(float t) {
        t = Mth.clamp(t, 0, 1) - 1;
        return 1 + 2.7f * t * t * t + 1.7f * t * t;
    }

    private static void shake(Stage st, int frame, int strength) {
        Random r = new Random(frame * 31L);
        st.view(r.nextInt(2 * strength + 1) - strength, r.nextInt(2 * strength + 1) - strength, -Stage.EDGE, Stage.H + Stage.EDGE);
    }

    private static void band(Stage st, int x, int y, int w, int h, int line) {
        st.rect(x, y, w, h, FairGui.INK);
        st.rect(x, y + 2, w, 2, line);
        st.rect(x, y + h - 4, w, 2, line);
    }

    // ---------------------------------------------------------------- entrée d'un boss

    private static void boss(Stage st, Minecraft mc, float f, int frame) {
        if (scene.mons().isEmpty()) return;
        Mon mon = scene.mons().get(0);
        if (cue(14, frame)) sound(mc, SoundEvents.WARDEN_HEARTBEAT, .8f, 1);
        if (cue(29, frame)) sound(mc, SoundEvents.WARDEN_HEARTBEAT, 1, 1);
        if (cue(44, frame)) {
            sound(mc, SoundEvents.GENERIC_EXPLODE.value(), .8f, .7f);
            ResourceLocation cry = ResourceLocation.fromNamespaceAndPath("cobblemon", "pokemon." + mon.species().getPath() + ".cry");
            if (mc.getSoundManager().getSoundEvent(cry) != null) sound(mc, SoundEvent.createVariableRangeEvent(cry), 1, 1);
        }
        if (frame < 14) {
            // L'écran tremble et se ferme.
            shake(st, frame, 4);
            st.flash(f / 18, 0x0C0618);
            curtains(st, Math.round(180 * ease(f / 13)));
            return;
        }
        if (frame < 84) {
            if (frame > 34 && frame < 48 || frame >= 56 && frame < 59) shake(st, frame, frame < 44 ? 3 : 6);
            bossImage(st, mon, f);
            return;
        }
        // L'image se coupe en deux et rend l'écran au jeu.
        float q = (f - 84) / 12;
        int d = Math.round(190 * q * q);
        st.view(0, -d, 0, 180);
        bossImage(st, mon, f);
        st.rect(0, 178, st.w, 2, WHITE);
        st.view(0, d, 180, Stage.H);
        bossImage(st, mon, f);
        st.rect(0, 180, st.w, 2, WHITE);
    }

    private static void bossImage(Stage st, Mon mon, float f) {
        PokeArt art = PokeArt.of(mon);
        var style = scene.title().getStyle().getColor();
        int tint = style == null ? 0xB060E0 : style.getValue();
        float k = Math.min(3, 250f / art.h);
        int half = Math.round(art.h * k / 2);
        st.g.pose().pushPose();
        if (f < 44) {
            rays(st, f, FairGui.shade(tint, .12f), FairGui.shade(tint, .22f));
            int rise = Math.round((1 - ease((f - 14) / 22)) * 90);
            art.silhouette(st, st.cx, 180 + half + rise, k, 0xFF0A0610, f % 10 < 5 ? 3 : 0, FairGui.shade(tint, 1));
            curtains(st, Math.round(180 - 140 * ease((f - 14) / 8)));
        } else {
            float a = f - 44;
            rays(st, f * 2, FairGui.shade(tint, .5f), FairGui.shade(tint, .78f));
            art.draw(st, st.cx, 170 + half + (int) (4 * Math.sin(a / 5)), k, 3, FairGui.INK);
            curtains(st, 40);
            if (a > 6) {
                String name = mon.name().getString().toUpperCase(), level = I18n.get("scene.cobblemonskyblock.level", mon.level());
                float scale = Math.min(6, (st.w - 140f) / st.font.width(name));
                int nw = st.wordWidth(name, scale);
                float x = -nw + (st.cx + nw / 2f) * ease((a - 6) / 6) + (a - 12) * .4f;
                band(st, -Stage.EDGE, 250, st.w + 2 * Stage.EDGE, 62, FairGui.shade(tint, 1));
                st.word(name, x, 281 - 3.5f * scale, scale, 0xFFFFF6E0, FairGui.shade(tint, 1.15f));
                if (a > 14) st.word(level, x + nw + 14, 281 + 3.5f * scale - 14, 2, GOLD_LIGHT, GOLD);
            }
            st.flash(1 - a / 6, 0xFFFFFF);
        }
        st.g.pose().popPose();
    }

    private static void curtains(Stage st, int h) {
        st.rect(-Stage.EDGE, -Stage.EDGE, st.w + 2 * Stage.EDGE, h + Stage.EDGE, FairGui.INK);
        st.rect(-Stage.EDGE, Stage.H - h, st.w + 2 * Stage.EDGE, h + Stage.EDGE, FairGui.INK);
    }

    private static void rays(Stage st, float f, int back, int color) {
        st.rect(-Stage.EDGE, -Stage.EDGE, st.w + 2 * Stage.EDGE, Stage.H + 2 * Stage.EDGE, back);
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI / 7 + f * .03;
            float x1 = st.cx + (float) (st.w * Math.cos(a)), y1 = 170 + (float) (st.w * Math.sin(a));
            float x2 = st.cx + (float) (st.w * Math.cos(a + .22)), y2 = 170 + (float) (st.w * Math.sin(a + .22));
            st.quad(st.cx, 170, x1, y1, x2, y2, x2, y2, color);
        }
    }

    // ---------------------------------------------------------------- Panthéon

    private static void hall(Stage st, Minecraft mc, float f, int frame) {
        if (scene.sides().isEmpty()) return;
        float out = (f - HALL_END + 8) / 8;
        int[] sky = {0xFF0E1430, 0xFF131B3E, 0xFF19244E, 0xFF202E60, 0xFF283A74};
        for (int i = 0; i < 5; i++) st.rect(0, i * 52, st.w, 52, sky[i]);
        st.rect(0, 260, st.w, 100, 0xFF2F2350);
        st.rect(0, 260, st.w, 3, 0xFF5A46A0);
        // Projecteurs qui balaient la scène.
        int sway = (int) (20 * Math.sin(f / 14));
        for (int from : new int[]{st.cx - 260, st.cx, st.cx + 260}) {
            st.quad(from, 0, st.cx - 60 + sway, 284, st.cx + 60 + sway, 284, from, 0, 0x22FFF0BE);
        }
        for (int y = -16; y < 16; y += 2) {
            int half = (int) (95 * Math.sqrt(1 - (y + 1) * (y + 1) / 256.0));
            st.rect(st.cx - half, 284 + y, 2 * half, 2, 0x5AFFF0BE);
        }

        List<Mon> team = scene.mons();
        for (int i = 0; i < Math.min(6, team.size()); i++) {
            float t = f - 34 - i * 7;
            if (t < 0) continue;
            if (cue(34 + i * 7, frame)) sound(mc, SoundEvents.NOTE_BLOCK_CHIME.value(), .8f + i * .12f, 1);
            int x = st.cx + TEAM[i][0], y = TEAM[i][1];
            for (int row = -6; row < 6; row += 2) {
                int half = (int) (34 * Math.sqrt(1 - (row + 1) * (row + 1) / 36.0));
                st.rect(x - half, y + row, 2 * half, 2, 0xFF1C1638);
            }
            PokeArt art = PokeArt.of(team.get(i));
            if (t < 6) art.silhouette(st, x, y + 2, overshoot(t / 6), WHITE, 0, 0);
            else art.draw(st, x, y + 2, 1, 1, FairGui.INK);
        }
        if (frame >= 6) {
            int drop = Math.round((1 - overshoot((f - 6) / 10)) * 260);
            st.body(FairGui.skin(scene.sides().get(0).name()), st.cx - 48, 92 - drop, 6, 2);
        }
        if (cue(18, frame)) sound(mc, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, .8f);
        if (frame >= 18) {
            String title = scene.title().getString();
            float scale = Math.min(4, (st.w - 40f) / st.font.width(title));
            st.word(title, st.cx - st.wordWidth(title, scale) / 2f, -40 + 66 * ease((f - 18) / 8), scale, GOLD_LIGHT, GOLD);
            confetti(st, f, frame);
        }
        if (frame >= 82) scores(st, Math.round(Stage.H + 4 - 48 * ease((f - 82) / 8)));
        st.flash(Math.max(1 - f / 8, out), 0);
    }

    private static void confetti(Stage st, float f, int frame) {
        Random r = new Random(4);
        for (int i = 0; i < 90; i++) {
            int x = r.nextInt(st.w), y = r.nextInt(400) - 400;
            float speed = 1.6f + r.nextFloat() * 1.8f;
            int yy = (int) (y + speed * (f - 18) * 3);
            if (yy < 0 || yy >= Stage.H) continue;
            st.rect((int) (x + 6 * Math.sin(f / 6 + x)), yy, 3, (frame / 4 + x) % 2 == 0 ? 1 : 3, CONFETTI[i % CONFETTI.length]);
        }
    }

    /** Une ligne en bas : tête, nom, jour atteint, captures et combats gagnés, pour quatre joueurs au plus. */
    private static void scores(Stage st, int y) {
        List<Side> sides = scene.sides().subList(0, Math.min(4, scene.sides().size()));
        st.rect(0, y, st.w, Stage.H - y, FairGui.INK);
        int cell = Math.min(260, (st.w - 20) / sides.size()), left = st.cx - cell * sides.size() / 2;
        boolean names = cell > 170;
        for (int i = 0; i < sides.size(); i++) {
            Side s = sides.get(i);
            int x = left + i * cell + 8, color = i == 0 ? FairGui.YELLOW : FairGui.CREAM;
            FairGui.face(st.g, s.name(), x, y + 13, 2);
            x += 24;
            if (names) {
                String name = st.font.plainSubstrByWidth(s.name(), cell - 165);
                st.g.drawString(st.font, name, x, y + 18, color, false);
                x += Math.min(cell - 160, st.font.width(name) + 14);
            }
            x = score(st, new ItemStack(Items.CLOCK), I18n.get("scene.cobblemonskyblock.day", s.day()), x, y, color);
            x = score(st, new ItemStack(CobblemonItems.POKE_BALL), String.valueOf(s.captures()), x, y, color);
            score(st, new ItemStack(Items.IRON_SWORD), String.valueOf(s.victories()), x, y, color);
        }
    }

    private static int score(Stage st, ItemStack icon, String value, int x, int y, int color) {
        st.g.renderItem(icon, x, y + 14);
        st.g.drawString(st.font, value, x + 19, y + 18, color, false);
        return x + 27 + st.font.width(value);
    }

    // ---------------------------------------------------------------- enseigne

    private static void renderSign(GuiGraphics g, Font font, float f) {
        String title = sign.title().getString(), sub = sign.subtitle().getString();
        int scale = font.width(title) * 2 + 30 > g.guiWidth() - 40 ? 1 : 2;
        int w = Math.min(g.guiWidth() - 20, Math.max(font.width(title) * scale, font.width(sub)) + 28);
        int h = sub.isEmpty() ? 30 : 42, x = (g.guiWidth() - w) / 2, rest = g.guiHeight() * 27 / 100;
        float up = Mth.clamp((f - SIGN_END + 8) / 8, 0, 1);
        int y = Math.round(rest - (rest + h + 10) * (1 - overshoot(f / 12) + up * up));
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        FairGui.chain(g, x + 12, 0, y);
        FairGui.chain(g, x + w - 15, 0, y);
        FairGui.shadow(g, x, y, w, h);
        FairGui.board(g, x, y, w, h, true);
        int tx = (g.guiWidth() - font.width(title) * scale) / 2;
        g.pose().pushPose();
        g.pose().translate(tx, y + 8, 0);
        g.pose().scale(scale, scale, 1);
        Integer color = sign.title().getStyle().getColor() == null ? null : sign.title().getStyle().getColor().getValue();
        FairGui.text(g, font, title, 0, 0, color == null ? GOLD : 0xFF000000 | color);
        g.pose().popPose();
        if (!sub.isEmpty()) FairGui.centered(g, font, sub, g.guiWidth() / 2, y + 28, FairGui.CREAM);
        FairGui.sprite(g, Sprite.MASCOT, x - 11, y - 12);
        g.pose().popPose();
    }
}

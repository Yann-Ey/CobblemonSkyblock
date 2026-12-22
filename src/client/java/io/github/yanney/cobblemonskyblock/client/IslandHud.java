package io.github.yanney.cobblemonskyblock.client;

import com.cobblemon.mod.common.client.CobblemonClient;
import io.github.yanney.cobblemonskyblock.client.FairGui.Sprite;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.network.ScenePayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Ce qui s'affiche par-dessus le jeu, sans panneau et seulement quand il se passe quelque chose :
 * <ul>
 *   <li>en haut, la barre du boss, ou les défenseurs du portail encore debout ;</li>
 *   <li>au-dessus de la météorite, une étincelle et sa distance une fois le faisceau allumé ;</li>
 *   <li>à droite, les notifications.</li>
 * </ul>
 * La touche H cache tout. En jeu, ni bois ni cadre : la fête foraine est réservée au menu et aux enseignes.
 */
final class IslandHud {
    /** Zone où le repère peut suivre sa cible : à gauche il y a l'équipe Cobblemon, en bas la barre d'objets. */
    private static final int LEFT = 60, RIGHT = 24, TOP = 48, BOTTOM = 64;
    private static final int GUARD_PURPLE = 0xB060E0;

    /** Caméra de la dernière image, pour savoir où une position du monde tombe sur l'écran. */
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    /** Arrivée de la barre (0 : rien à montrer), dernière image, jauge affichée et trace de ce qui vient d'être perdu. */
    private static long barSince, barLast;
    private static float shown, ghost;

    private IslandHud() {}

    static void captureCamera(WorldRenderContext context) {
        if (ClientHud.hud.meteor().isEmpty()) {
            return;
        }
        VIEW.set(context.projectionMatrix()).mul(context.positionMatrix());
        camera = context.camera().getPosition();
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !ClientHud.visible || Scenes.playing()) {
            return;
        }
        // En combat, l'interface de Cobblemon prend toute la place.
        if (CobblemonClient.INSTANCE.getBattle() != null) {
            return;
        }
        Notices.render(g, mc.font);
        HudPayload hud = ClientHud.hud;
        if (hud.boss().isPresent()) {
            boss(g, mc.font, hud.boss().get());
        } else if (hud.defense().isPresent()) {
            defense(g, mc.font, hud.defense().get());
        } else {
            barSince = 0;
        }
        hud.meteor().ifPresent(at -> marker(g, mc, at, delta.getGameTimeDeltaPartialTick(false)));
    }

    // ---------------------------------------------------------------- barre du haut

    private static void boss(GuiGraphics g, Font font, HudPayload.Boss boss) {
        ScenePayload.Mon mon = boss.mon();
        int y = bar(g, font, boss.health() / 1000f, boss.color(), mon.shiny() ? 0xFFFFD45A : FairGui.CREAM,
                mon.name().getString(), String.valueOf(mon.level()));
        int x = barX(g);
        PokeArt.of(mon).head(g, x + 2, y + 2, 8);
        if (mon.shiny()) {
            FairGui.sprite(g, Sprite.SPARKLE, x + 27, y - 4);
        }
    }

    private static void defense(GuiGraphics g, Font font, HudPayload.Defense defense) {
        int y = bar(g, font, defense.left() / (float) defense.total(), GUARD_PURPLE, FairGui.CREAM,
                I18n.get("hud.cobblemonskyblock.defense"), defense.left() + "/" + defense.total());
        int x = barX(g);
        FairGui.round(g, x + 2, y + 2, 32, 32, 8, 0xFF3A2452);
        g.pose().pushPose();
        g.pose().translate(x + 2, y + 2, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(new ItemStack(Items.ENDER_EYE), 0, 0);
        g.pose().popPose();
    }

    private static int barX(GuiGraphics g) {
        return g.guiWidth() / 2 - 84;
    }

    /** Rond du portrait, nom, valeur et jauge en gélule ; la barre descend à l'arrivée. Renvoie sa hauteur. */
    private static int bar(GuiGraphics g, Font font, float fill, int color, int ring, String name, String value) {
        long now = Util.getMillis();
        if (barSince == 0) {
            barSince = now;
            barLast = now;
            shown = ghost = 0;
        }
        float t = (now - barSince) / 1000f, step = Math.min(.1f, (now - barLast) / 1000f);
        barLast = now;
        // La jauge se remplit à l'arrivée, puis suit la valeur ; la partie perdue s'efface plus lentement.
        if (t > .3f) {
            shown = Mth.approach(shown, fill, step * 1.6f);
        }
        ghost = Math.max(shown, ghost - step * .35f);
        int x = barX(g), y = Math.round(-44 + 50 * Scenes.overshoot(t / .42f));
        FairGui.gauge(g, x + 30, y + 17, 138, 9, shown, ghost,
                FairGui.shade(color, 1.3f), FairGui.shade(color, 1), FairGui.shade(color, .62f));
        FairGui.round(g, x, y, 36, 36, 10, FairGui.INK);
        FairGui.round(g, x + 1, y + 1, 34, 34, 9, ring);
        FairGui.text(g, font, name, x + 40, y + 6, FairGui.CREAM);
        FairGui.text(g, font, value, x + 166 - font.width(value), y + 6, FairGui.YELLOW);
        return y;
    }

    // ---------------------------------------------------------------- repère de la météorite

    private static void marker(GuiGraphics g, Minecraft mc, BlockPos meteor, float partial) {
        Vec3 at = meteor.getCenter();
        String value = Math.round(at.distanceTo(mc.player.getEyePosition(partial))) + " m";
        Vec3 rel = at.subtract(camera);
        Vector4f clip = VIEW.transform(new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1));
        float w = Math.max(0.01f, Math.abs(clip.w));
        int half = mc.font.width(value) / 2 + 2;
        int left = LEFT + half, right = g.guiWidth() - RIGHT - half;
        float px = (clip.x / w + 1) / 2 * g.guiWidth(), py = (1 - clip.y / w) / 2 * g.guiHeight() - 26;
        // Derrière nous : le repère va sur le bord du côté où il faut tourner.
        if (clip.w <= 0) {
            px = clip.x < 0 ? -1 : g.guiWidth() + 1;
        }
        int x = Mth.clamp(Math.round(px), left, right);
        int y = clip.w <= 0 ? g.guiHeight() / 2 - 40 : Mth.clamp(Math.round(py), TOP, g.guiHeight() - BOTTOM);
        y = Notices.below(x + half + 12, y, 25);
        FairGui.sprite(g, Sprite.SPARKLE, x - 6, y);
        FairGui.centered(g, mc.font, value, x, y + 15, FairGui.CREAM);
        if (px < left) {
            arrow(g, x - half - 6, y + 9, -1);
        } else if (px > right) {
            arrow(g, x + half + 6, y + 9, 1);
        }
    }

    /** Pointe de flèche cernée d'encre, vers la gauche (-1) ou la droite (1). */
    private static void arrow(GuiGraphics g, int x, int cy, int dir) {
        for (int border = 1; border >= 0; border--) {
            for (int i = -border; i < 5 + border; i++) {
                int reach = Math.max(0, 4 - i) + border;
                int cx = x + dir * i;
                if (i <= 4 + border) g.fill(cx, cy - reach, cx + 1, cy + reach + 1, border == 1 ? FairGui.INK : FairGui.YELLOW);
            }
        }
    }
}

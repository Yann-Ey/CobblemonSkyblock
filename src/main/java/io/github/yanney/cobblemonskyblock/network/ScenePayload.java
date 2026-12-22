package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Serveur → client : joue une scène par-dessus le jeu.
 *
 * @param kind     {@link #SIGN} (enseigne), {@link #BOSS} (entrée d'un boss) ou {@link #HALL} (Panthéon)
 * @param title    texte de l'enseigne ou titre du Panthéon ; pour un boss, sa couleur est celle de la scène
 * @param subtitle seconde ligne de l'enseigne
 * @param sides    au Panthéon, le gagnant puis les autres joueurs
 * @param mons     le boss, ou l'équipe du gagnant
 */
public record ScenePayload(int kind, Component title, Component subtitle, List<Side> sides, List<Mon> mons)
        implements CustomPacketPayload {
    public static final int SIGN = 0, BOSS = 1, HALL = 2;

    /** Un joueur : son nom, le jour atteint, ses captures et ses combats gagnés. */
    public record Side(String name, int day, int captures, int victories) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Side> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Side::name,
                ByteBufCodecs.VAR_INT, Side::day,
                ByteBufCodecs.VAR_INT, Side::captures,
                ByteBufCodecs.VAR_INT, Side::victories,
                Side::new);
    }

    /** Un Pokémon à dessiner ; {@code dex} vaut 0 pour une forme spéciale, qui n'a pas d'image à son numéro. */
    public record Mon(Component name, ResourceLocation species, int dex, List<String> aspects, int level) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Mon> CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Mon::name,
                ResourceLocation.STREAM_CODEC, Mon::species,
                ByteBufCodecs.VAR_INT, Mon::dex,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Mon::aspects,
                ByteBufCodecs.VAR_INT, Mon::level,
                Mon::new);

        public boolean shiny() {
            return aspects.contains("shiny");
        }
    }

    public static final Type<ScenePayload> TYPE = new Type<>(CobblemonSkyblock.id("scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScenePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScenePayload::kind,
            ComponentSerialization.STREAM_CODEC, ScenePayload::title,
            ComponentSerialization.STREAM_CODEC, ScenePayload::subtitle,
            Side.CODEC.apply(ByteBufCodecs.list()), ScenePayload::sides,
            Mon.CODEC.apply(ByteBufCodecs.list()), ScenePayload::mons,
            ScenePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

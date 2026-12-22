package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;

/**
 * Serveur → client, seulement quand quelque chose change : de quoi dessiner la barre du haut et le repère.
 *
 * @param boss    boss à portée du joueur
 * @param defense défense du portail en cours
 * @param meteor  météorite à rejoindre, une fois son faisceau allumé
 */
public record HudPayload(Optional<Boss> boss, Optional<Defense> defense, Optional<BlockPos> meteor) implements CustomPacketPayload {
    public static final HudPayload EMPTY = new HudPayload(Optional.empty(), Optional.empty(), Optional.empty());

    /** Un boss, ses PV restants en millièmes et la couleur de sa jauge. */
    public record Boss(ScenePayload.Mon mon, int health, int color) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Boss> CODEC = StreamCodec.composite(
                ScenePayload.Mon.CODEC, Boss::mon,
                ByteBufCodecs.VAR_INT, Boss::health,
                ByteBufCodecs.INT, Boss::color,
                Boss::new);
    }

    /** Défenseurs du portail encore debout, sur le nombre de départ. */
    public record Defense(int left, int total) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Defense> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Defense::left,
                ByteBufCodecs.VAR_INT, Defense::total,
                Defense::new);
    }

    public static final Type<HudPayload> TYPE = new Type<>(CobblemonSkyblock.id("hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HudPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(Boss.CODEC), HudPayload::boss,
            ByteBufCodecs.optional(Defense.CODEC), HudPayload::defense,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), HudPayload::meteor,
            HudPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

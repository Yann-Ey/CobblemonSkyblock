package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Client → serveur : enregistre les réglages du menu ({@code keys} / {@code values}), puis lance les vérifications
 * d'avant tournage, la copie de secours du monde, ou rien de plus selon {@code action}.
 */
public record SaveSetupPayload(int action, List<String> keys, List<Integer> values) implements CustomPacketPayload {
    public static final int SAVE = 0;
    public static final int CHECK = 1;
    public static final int BACKUP = 2;

    private static final StreamCodec<RegistryFriendlyByteBuf, List<String>> STRINGS =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).cast();
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Integer>> INTS =
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).cast();

    public static final Type<SaveSetupPayload> TYPE = new Type<>(CobblemonSkyblock.id("save_setup"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SaveSetupPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SaveSetupPayload::action,
            STRINGS, SaveSetupPayload::keys,
            INTS, SaveSetupPayload::values,
            SaveSetupPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

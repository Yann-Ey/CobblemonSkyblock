package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Serveur → client : ouvre le menu des réglages, avec les joueurs connectés. */
public record OpenSetupPayload(List<SetupOption> options, List<String> players) implements CustomPacketPayload {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<String>> STRINGS =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).cast();

    public static final Type<OpenSetupPayload> TYPE = new Type<>(CobblemonSkyblock.id("open_setup"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSetupPayload> CODEC = StreamCodec.composite(
            SetupOption.CODEC.apply(ByteBufCodecs.list()), OpenSetupPayload::options,
            STRINGS, OpenSetupPayload::players,
            OpenSetupPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

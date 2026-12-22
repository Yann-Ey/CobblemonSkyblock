package io.github.yanney.cobblemonskyblock.network;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Serveur → client : petite notification à droite, l'image d'un objet et deux ou trois mots. */
public record NoticePayload(ItemStack icon, Component text) implements CustomPacketPayload {
    public static final Type<NoticePayload> TYPE = new Type<>(CobblemonSkyblock.id("notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoticePayload> CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, NoticePayload::icon,
            ComponentSerialization.STREAM_CODEC, NoticePayload::text,
            NoticePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

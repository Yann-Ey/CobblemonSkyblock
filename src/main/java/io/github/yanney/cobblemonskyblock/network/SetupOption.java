package io.github.yanney.cobblemonskyblock.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Un réglage du menu. Les valeurs sont des entiers (les pourcentages en %, les durées
 * en secondes) ; {@code kind} dit comment l'afficher (voir les constantes).
 */
public record SetupOption(String key, String category, String icon, int kind, int value, int min, int max, int step) {
    public static final int BOOL = 0, PERCENT = 1, SECONDS = 2, NUMBER = 3;

    public static final StreamCodec<RegistryFriendlyByteBuf, SetupOption> CODEC = new StreamCodec<>() {
        @Override
        public SetupOption decode(RegistryFriendlyByteBuf buf) {
            return new SetupOption(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SetupOption o) {
            ByteBufCodecs.STRING_UTF8.encode(buf, o.key());
            ByteBufCodecs.STRING_UTF8.encode(buf, o.category());
            ByteBufCodecs.STRING_UTF8.encode(buf, o.icon());
            buf.writeVarInt(o.kind());
            buf.writeVarInt(o.value());
            buf.writeVarInt(o.min());
            buf.writeVarInt(o.max());
            buf.writeVarInt(o.step());
        }
    };

    public SetupOption withValue(int v) {
        return new SetupOption(key, category, icon, kind, Math.max(min, Math.min(max, v)), min, max, step);
    }
}

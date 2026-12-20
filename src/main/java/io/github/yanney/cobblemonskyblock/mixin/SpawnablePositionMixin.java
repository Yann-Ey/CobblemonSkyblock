package io.github.yanney.cobblemonskyblock.mixin;

import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import io.github.yanney.cobblemonskyblock.spawning.AnyBiomeSpawning;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Remplace le biome que Cobblemon lit pendant une tentative d'apparition (voir {@link AnyBiomeSpawning}).
 *
 * <p>{@code SpawnablePosition} est une classe Kotlin de Cobblemon : sa propriété {@code biomeHolder}
 * devient la méthode Java {@code getBiomeHolder()}, et la propriété {@code biome} passe par elle.
 * {@code remap = false} car ce n'est pas une classe de Minecraft.</p>
 */
@Mixin(value = SpawnablePosition.class, remap = false)
public abstract class SpawnablePositionMixin {

    @Inject(method = "getBiomeHolder", at = @At("HEAD"), cancellable = true)
    private void cobblemonskyblock$anyBiome(CallbackInfoReturnable<Holder<Biome>> cir) {
        SpawnablePosition self = (SpawnablePosition) (Object) this;
        Holder<Biome> biome = AnyBiomeSpawning.pick(self.getWorld(), self.getPosition());
        if (biome != null) {
            cir.setReturnValue(biome);
        }
    }
}

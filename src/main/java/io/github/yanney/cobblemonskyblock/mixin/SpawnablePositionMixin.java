package io.github.yanney.cobblemonskyblock.mixin;

import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import io.github.yanney.cobblemonskyblock.spawning.AnyBiomeSpawning;
import io.github.yanney.cobblemonskyblock.spawning.SpawnBalance;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import com.cobblemon.mod.common.api.spawning.position.FlooredSpawnablePosition;
import net.minecraft.tags.BlockTags;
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

    /** Pokémon clés plus fréquents dans un monde One Block (voir {@link SpawnBalance}). */
    @Inject(method = "getWeight", at = @At("RETURN"), cancellable = true)
    private void cobblemonskyblock$keyPokemon(SpawnDetail detail, CallbackInfoReturnable<Float> cir) {
        SpawnablePosition self = (SpawnablePosition) (Object) this;
        // Pas d'apparition sur les feuilles : sur l'arbre de l'île, presque tout apparaissait là-haut
        // (Burmy, Chenipan…), les drops restaient sur la canopée puis tombaient dans le vide,
        // et Onix n'apparaissait plus (0 pierre en 4 h, test S36).
        if (self instanceof FlooredSpawnablePosition floored
                && floored.getBaseBlock().is(BlockTags.LEAVES)
                && SpawnBalance.isOneBlock(self.getWorld())) {
            cir.setReturnValue(0F);
            return;
        }
        cir.setReturnValue(SpawnBalance.adjustWeight(self.getWorld(), detail, cir.getReturnValueF()));
    }
}

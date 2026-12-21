package io.github.yanney.cobblemonskyblock.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sur une île d'un seul bloc, un Pokémon qui apparaît sur la case du joueur (Onix, Aron…)
 * le poussait dans le vide. Un Pokémon et un joueur ne se poussent donc plus.
 * Vrai des deux côtés : la poussée du joueur est calculée par le client.
 */
@Mixin(Entity.class)
public abstract class EntityPushMixin {

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void cobblemonskyblock$noPokemonPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if ((self instanceof Player && other instanceof PokemonEntity)
                || (self instanceof PokemonEntity && other instanceof Player)) {
            ci.cancel();
        }
    }
}

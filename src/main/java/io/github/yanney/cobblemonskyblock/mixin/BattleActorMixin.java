package io.github.yanney.cobblemonskyblock.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import io.github.yanney.cobblemonskyblock.boss.RayquazaBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Laisse Rayquaza sauvage choisir la Méga-Évolution (l'IA de Cobblemon n'utilise jamais les gimmicks). */
@Mixin(value = BattleActor.class, remap = false)
public abstract class BattleActorMixin {
    @Inject(method = "setActionResponses", at = @At("HEAD"))
    private void cobblemonskyblock$megaRayquaza(List<? extends ShowdownActionResponse> responses, CallbackInfo ci) {
        try {
            RayquazaBoss.onActionResponses((BattleActor) (Object) this, responses);
        } catch (RuntimeException e) {
            io.github.yanney.cobblemonskyblock.CobblemonSkyblock.LOGGER.error("Méga de Rayquaza : choix non modifié", e);
        }
    }
}

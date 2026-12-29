package io.github.yanney.cobblemonskyblock.mixin.client;

import io.github.yanney.cobblemonskyblock.client.CobbleMiner;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minage automatique : tient le clic gauche à la place du joueur, même quand la fenêtre est en arrière-plan. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow protected int missTime;

    @Shadow public abstract boolean isWindowActive();

    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
    private boolean cobblemonskyblock$holdAttack(boolean attacking) {
        if (!CobbleMiner.isActive()) return attacking;
        // Un écran fermé laisse 10 000 ticks d'attente avant de pouvoir casser à nouveau.
        missTime = 0;
        return CobbleMiner.isOnTarget();
    }

    /** Le jeu ne se met pas en pause quand on passe sur une autre fenêtre. Échap marche toujours. */
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void cobblemonskyblock$keepRunning(boolean pauseOnly, CallbackInfo ci) {
        if (CobbleMiner.isActive() && !isWindowActive()) ci.cancel();
    }
}

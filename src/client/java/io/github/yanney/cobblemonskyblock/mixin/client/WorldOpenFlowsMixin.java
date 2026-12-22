package io.github.yanney.cobblemonskyblock.mixin.client;

import com.mojang.serialization.Lifecycle;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pas d'écran « Paramètres expérimentaux » à la création d'un monde One Block (la dimension Espace et le
 * générateur vide viennent d'un pack de données, que Minecraft classe toujours « expérimental »).
 * Désactivable avec {@code hideExperimentalWarning=false}.
 */
@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {
    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
    private static Lifecycle cobblemonskyblock$stableLifecycle(Lifecycle lifecycle) {
        return SkyblockConfig.get().hideExperimentalWarning ? Lifecycle.stable() : lifecycle;
    }
}

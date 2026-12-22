package io.github.yanney.cobblemonskyblock.mixin.client;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** « Créer un nouveau monde » propose le One Block d'office : sinon on obtient un monde normal sans s'en rendre compte. */
@Mixin(CreateWorldScreen.class)
public class CreateWorldScreenMixin {
    @Unique
    private static final ResourceKey<WorldPreset> cobblemonskyblock$ONE_BLOCK =
            ResourceKey.create(Registries.WORLD_PRESET, CobblemonSkyblock.id("one_block"));

    @Inject(method = "openFresh", at = @At("TAIL"))
    private static void cobblemonskyblock$oneBlockFirst(Minecraft minecraft, Screen parent, CallbackInfo info) {
        if (!(minecraft.screen instanceof CreateWorldScreen screen)) return;
        WorldCreationUiState state = screen.getUiState();
        state.getNormalPresetList().stream()
                .filter(entry -> entry.preset() != null && entry.preset().is(cobblemonskyblock$ONE_BLOCK))
                .findFirst()
                .ifPresent(state::setWorldType);
    }
}

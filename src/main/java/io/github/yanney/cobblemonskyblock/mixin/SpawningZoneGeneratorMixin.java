package io.github.yanney.cobblemonskyblock.mixin;

import com.cobblemon.mod.common.api.spawning.CobblemonSpawningZoneGenerator;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningZoneInput;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.yanney.cobblemonskyblock.spawning.SpawnRoom;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Les joueurs et leurs Pokémon ne bloquent plus les apparitions (voir {@link SpawnRoom}). */
@Mixin(value = CobblemonSpawningZoneGenerator.class, remap = false)
public abstract class SpawningZoneGeneratorMixin {

    @ModifyExpressionValue(method = "generate", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> cobblemonskyblock$ownTeamDoesNotBlock(List<Entity> nearby, @Local(argsOnly = true) SpawningZoneInput input) {
        return SpawnRoom.blocking(input.getWorld(), nearby);
    }
}

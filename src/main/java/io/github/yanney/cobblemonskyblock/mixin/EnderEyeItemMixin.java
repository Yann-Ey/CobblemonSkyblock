package io.github.yanney.cobblemonskyblock.mixin;

import io.github.yanney.cobblemonskyblock.temple.TemplePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Dans un monde One Block, l'œil de l'Ender ne cherche pas de fort (il n'y en a pas) :
 * il vole vers le temple de l'Espace.
 */
@Mixin(EnderEyeItem.class)
public abstract class EnderEyeItemMixin {

    @Redirect(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;findNearestMapStructure(Lnet/minecraft/tags/TagKey;Lnet/minecraft/core/BlockPos;IZ)Lnet/minecraft/core/BlockPos;"))
    private BlockPos cobblemonskyblock$pointToTemple(ServerLevel level, TagKey<Structure> tag, BlockPos from, int radius, boolean skipKnown) {
        BlockPos temple = TemplePlacer.center(level);
        return temple != null ? temple : level.findNearestMapStructure(tag, from, radius, skipKnown);
    }
}

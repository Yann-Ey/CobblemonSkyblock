package io.github.yanney.cobblemonskyblock.space;

import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Ne stocke rien : sa seule présence fait dessiner le faisceau côté client. */
public class MeteorBeamBlockEntity extends BlockEntity {
    public MeteorBeamBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.METEOR_BEAM_ENTITY, pos, state);
    }
}

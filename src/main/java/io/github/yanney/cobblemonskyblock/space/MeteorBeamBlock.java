package io.github.yanney.cobblemonskyblock.space;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Source invisible du faisceau violet de la météorite : pas de balise visible, le faisceau est dessiné
 * directement par le client (voir MeteorBeamRenderer), plus large qu'une balise et à travers la roche.
 */
public class MeteorBeamBlock extends BaseEntityBlock {
    public static final MapCodec<MeteorBeamBlock> CODEC = simpleCodec(MeteorBeamBlock::new);

    public MeteorBeamBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeteorBeamBlockEntity(pos, state);
    }
}

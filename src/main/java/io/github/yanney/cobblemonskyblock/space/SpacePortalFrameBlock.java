package io.github.yanney.cobblemonskyblock.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/** Cadre du portail de l'Espace : on y met un œil de l'Ender, comme un portail de l'End. */
public class SpacePortalFrameBlock extends Block {
    public static final BooleanProperty EYE = BlockStateProperties.EYE;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public SpacePortalFrameBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EYE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EYE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.ENDER_EYE)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (state.getValue(EYE)) {
            // Cadre déjà rempli : on consomme le clic pour que l'œil ne soit pas lancé dans le ciel.
            return ItemInteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(EYE, true), Block.UPDATE_CLIENTS);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
            SpacePortal.onEyePlaced(server, pos, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}

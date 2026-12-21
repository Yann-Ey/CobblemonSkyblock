package io.github.yanney.cobblemonskyblock.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yanney.cobblemonskyblock.space.MeteorBeamBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;

/**
 * Le faisceau violet de la météorite, dessiné comme celui d'une balise vanilla (même texture, même animation),
 * mais sans balise visible, 3 fois plus large et visible de loin (jusqu'à 512 blocs si le chunk est chargé).
 */
public class MeteorBeamRenderer implements BlockEntityRenderer<MeteorBeamBlockEntity> {
    private static final int PURPLE = 0xFFB04DFF;
    private static final int HEIGHT = 1024;

    @Override
    public void render(MeteorBeamBlockEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        if (entity.getLevel() == null) {
            return;
        }
        long gameTime = entity.getLevel().getGameTime();
        // Cœur du faisceau (rayon 0,6) + halo (rayon 0,9) : environ 2 blocs de large, contre 0,5 pour une balise.
        BeaconRenderer.renderBeaconBeam(poseStack, buffer, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, gameTime,
                0, HEIGHT, PURPLE, 0.6F, 0.9F);
    }

    @Override
    public boolean shouldRenderOffScreen(MeteorBeamBlockEntity entity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public boolean shouldRender(MeteorBeamBlockEntity entity, Vec3 cameraPos) {
        return Vec3.atCenterOf(entity.getBlockPos()).multiply(1.0, 0.0, 1.0)
                .closerThan(cameraPos.multiply(1.0, 0.0, 1.0), getViewDistance());
    }
}

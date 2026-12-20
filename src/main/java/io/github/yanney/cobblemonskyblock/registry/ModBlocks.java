package io.github.yanney.cobblemonskyblock.registry;

import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import io.github.yanney.cobblemonskyblock.space.SpacePortalBlock;
import io.github.yanney.cobblemonskyblock.space.SpacePortalFrameBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Blocs du mod : le cadre et la surface du portail de l'Espace. */
public final class ModBlocks {
    public static final SpacePortalFrameBlock SPACE_PORTAL_FRAME = register("space_portal_frame",
            new SpacePortalFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(SpacePortalFrameBlock.EYE) ? 7 : 1)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()), true);

    public static final SpacePortalBlock SPACE_PORTAL = register("space_portal",
            new SpacePortalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .noCollission()
                    .lightLevel(state -> 15)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)), false);

    private ModBlocks() {}

    private static <T extends Block> T register(String name, T block, boolean withItem) {
        Registry.register(BuiltInRegistries.BLOCK, CobblemonSkyblock.id(name), block);
        if (withItem) {
            Registry.register(BuiltInRegistries.ITEM, CobblemonSkyblock.id(name), new BlockItem(block, new Item.Properties()));
        }
        return block;
    }

    /** Force le chargement de la classe (et donc l'enregistrement des blocs). */
    public static void init() {}
}

package io.github.yanney.cobblemonskyblock.gametest;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.debug.ModRandom;
import io.github.yanney.cobblemonskyblock.registry.ModBlocks;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import io.github.yanney.cobblemonskyblock.space.SpacePortalFrameBlock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Tests en jeu automatiques du portail de l'Espace (vrai serveur Minecraft + Cobblemon, sans écran).
 * Lancés par {@code ./gradlew runGametest} et par la CI.
 */
/* Le portail est unique par monde : chaque test a son propre « batch » pour ne pas tourner en même temps. */
public class SpacePortalGameTest implements FabricGameTest {

    /** Le portail : 12 cadres vides autour d'un trou d'air de 3x3. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portail_1")
    public void portalHasTwelveEmptyFramesAroundAHole(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 2, 3);
        SpacePortal.build(helper.getLevel(), helper.absolutePos(center));
        int frames = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 2 && Math.min(Math.abs(dx), Math.abs(dz)) <= 1;
                if (ring) {
                    helper.assertBlockPresent(ModBlocks.SPACE_PORTAL_FRAME, pos);
                    helper.assertBlockProperty(pos, SpacePortalFrameBlock.EYE, false);
                    frames++;
                } else if (Math.max(Math.abs(dx), Math.abs(dz)) <= 1) {
                    helper.assertBlockState(pos, state -> state.isAir(), () -> "le trou du portail doit être vide");
                }
            }
        }
        helper.assertTrue(frames == 12, "12 cadres attendus, trouvés : " + frames);
        helper.succeed();
    }

    /**
     * La défense : des Pokémon apparaissent, ne disparaissent pas tout seuls,
     * et le portail s'ouvre dès qu'ils ont tous quitté le combat.
     */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portail_2", timeoutTicks = 400)
    public void defenseOpensPortalWhenAllDefendersAreGone(GameTestHelper helper) {
        ModRandom.setSeed(42L);
        BlockPos center = new BlockPos(3, 2, 3);
        ServerLevel level = helper.getLevel();
        // Un sol pour que les défenseurs aient où se poser.
        for (int x = -10; x <= 16; x++) {
            for (int z = -10; z <= 16; z++) {
                level.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        SpacePortal.build(level, helper.absolutePos(center));
        helper.assertTrue(SpacePortal.forceDefense(level), "la défense doit pouvoir démarrer");
        ModRandom.setSeed(null);
        AABB area = new AABB(helper.absolutePos(center)).inflate(16);
        List<PokemonEntity> defenders = level.getEntitiesOfClass(PokemonEntity.class, area);
        helper.assertTrue(!defenders.isEmpty(), "aucun défenseur n'est apparu");
        for (PokemonEntity defender : defenders) {
            helper.assertTrue(defender.isPersistenceRequired(), "un défenseur peut disparaître tout seul (portail bloqué)");
        }
        defenders.forEach(entity -> entity.remove(Entity.RemovalReason.KILLED));
        helper.succeedWhen(() -> helper.assertBlockPresent(ModBlocks.SPACE_PORTAL, center));
    }

    /** Le portail se pose dans une salle couverte, pas sur une terrasse à ciel ouvert. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portail_salle")
    public void portalGoesInsideACoveredHall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos min = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos max = helper.absolutePos(new BlockPos(8, 9, 8));
        // Une terrasse sans toit : refusée.
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        BlockPos wrong = SpacePortal.findHall(level, min, max, min);
        if (wrong != null) {
            StringBuilder above = new StringBuilder();
            for (int y = 1; y <= 9; y++) {
                above.append(y).append('=').append(level.getBlockState(wrong.above(y)).getBlock()).append(' ');
            }
            helper.fail("Une terrasse sans toit a été choisie : " + helper.relativePos(wrong) + " " + above);
            return;
        }
        // Avec un toit : c'est une salle, le portail va au centre, posé sur le sol.
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, 8, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        BlockPos floor = SpacePortal.findHall(level, min, max, helper.absolutePos(new BlockPos(4, 1, 4)));
        if (floor == null) {
            helper.fail("Aucune salle trouvée sous le toit");
            return;
        }
        BlockPos rel = helper.relativePos(floor);
        if (rel.getY() != 1) {
            helper.fail("Portail pas posé sur le sol de la salle : " + rel);
            return;
        }
        helper.succeed();
    }
}

package io.github.yanney.cobblemonskyblock.gametest;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.boss.HeatranLair;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/**
 * Heatran sort bien du bassin de lave, une seule fois, et ne disparaît pas tout seul.
 * Joué dans la zone de test de l'Overworld : sans joueur, les entités d'un chunk du Nether
 * ne sont pas actives sur le serveur de test (constaté), ce qui fausserait le test.
 */
public class HeatranGameTest implements FabricGameTest {

    @GameTest(template = EMPTY_STRUCTURE, batch = "heatran", timeoutTicks = 200)
    public void heatranEmergesOnceFromTheLavaPool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pool = new BlockPos(2, 2, 2);
        helper.setBlock(pool.below(), Blocks.NETHERRACK);
        helper.setBlock(pool, Blocks.LAVA);
        int previousDelay = SkyblockConfig.get().heatranEmergeTicks;
        SkyblockConfig.get().heatranEmergeTicks = 20;
        BlockPos absolute = helper.absolutePos(pool);
        helper.assertTrue(HeatranLair.start(level, absolute), "le bouillonnement doit démarrer");
        helper.assertFalse(HeatranLair.start(level, absolute), "Heatran ne doit sortir qu'une fois par monde");
        SkyblockConfig.get().heatranEmergeTicks = previousDelay;
        helper.succeedWhen(() -> {
            UUID id = HeatranLair.heatranId(level.getServer());
            helper.assertTrue(id != null, "Heatran n'est pas encore sorti");
            helper.assertTrue(level.getEntity(id) instanceof PokemonEntity, "Heatran sorti puis disparu");
            PokemonEntity heatran = (PokemonEntity) level.getEntity(id);
            helper.assertTrue("heatran".equals(heatran.getPokemon().getSpecies().getResourceIdentifier().getPath()), "mauvaise espèce");
            helper.assertTrue(heatran.isPersistenceRequired(), "Heatran peut disparaître tout seul");
            helper.assertTrue(heatran.blockPosition().closerThan(absolute, 4), "Heatran loin du bassin : " + heatran.blockPosition());
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.moveTo(heatran.blockPosition().above(2), 0, 0);
            var boss = HeatranLair.bossSeenBy(player);
            helper.assertTrue(boss.isPresent() && boss.get().health() == 1000, "barre de boss absente ou entamée : " + boss);
            player.moveTo(heatran.blockPosition().offset(100, 0, 0), 0, 0);
            helper.assertTrue(HeatranLair.bossSeenBy(player).isEmpty(), "barre de boss visible à 100 blocs");
            heatran.discard();
        });
    }
}

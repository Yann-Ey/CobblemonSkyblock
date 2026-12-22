package io.github.yanney.cobblemonskyblock.gametest;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.config.SkyblockConfig;
import io.github.yanney.cobblemonskyblock.display.Hud;
import io.github.yanney.cobblemonskyblock.network.HudPayload;
import io.github.yanney.cobblemonskyblock.space.SpacePortal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/** Ce que le serveur dit d'afficher à chaque joueur : barre du haut et repère de la météorite. */
public class HudGameTest implements FabricGameTest {

    /** Les gardiens restants se lisent près du portail, pas de loin, et disparaissent avec le dernier. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "hud_defense", timeoutTicks = 200)
    public void defendersAreShownOnlyNearThePortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(3, 2, 3));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SpacePortal.build(level, center);
        helper.assertTrue(SpacePortal.forceDefense(level), "la défense doit pouvoir démarrer");

        int total = SkyblockConfig.get().portalDefenders;
        player.moveTo(center.above(3), 0, 0);
        HudPayload near = Hud.of(player);
        helper.assertTrue(near.defense().equals(Optional.of(new HudPayload.Defense(total, total))), "gardiens affichés : " + near.defense());
        player.moveTo(center.offset(200, 0, 0), 0, 0);
        helper.assertTrue(Hud.of(player).defense().isEmpty(), "gardiens affichés à 200 blocs du portail");

        player.moveTo(center.above(3), 0, 0);
        level.getEntitiesOfClass(PokemonEntity.class, new AABB(center).inflate(16)).forEach(e -> e.remove(Entity.RemovalReason.KILLED));
        helper.succeedWhen(() -> helper.assertTrue(Hud.of(player).defense().isEmpty(), "la barre reste après le dernier gardien"));
    }
}

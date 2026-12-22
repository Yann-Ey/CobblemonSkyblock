package io.github.yanney.cobblemonskyblock.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonskyblock.spawning.SpawnRoom;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/** Un Pokémon sorti de sa Ball ou un ami ne bloque plus les apparitions ; un sauvage ou un animal, toujours. */
public class SpawnRoomGameTest implements FabricGameTest {

    @GameTest(template = EMPTY_STRUCTURE, batch = "place_libre")
    public void onlyWildCreaturesBlockSpawns(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Pokemon owned = PokemonSpecies.getByName("pikachu").create(10);
        Cobblemon.INSTANCE.getStorage().getParty(player).add(owned);
        Entity mine = new PokemonEntity(helper.getLevel(), owned, CobblemonEntities.POKEMON);
        Entity wild = new PokemonEntity(helper.getLevel(), PokemonSpecies.getByName("eevee").create(10), CobblemonEntities.POKEMON);
        Entity cow = EntityType.COW.create(helper.getLevel());
        List<Entity> nearby = List.of(player, mine, wild, cow);
        helper.assertTrue(SpawnRoom.withoutTeams(nearby).equals(List.of(wild, cow)), "seuls le sauvage et la vache doivent compter");
        helper.assertTrue(SpawnRoom.blocking(helper.getLevel(), nearby) == nearby, "un monde normal ne doit pas changer");
        helper.succeed();
    }
}

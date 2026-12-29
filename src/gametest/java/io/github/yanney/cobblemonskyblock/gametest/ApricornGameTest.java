package io.github.yanney.cobblemonskyblock.gametest;

import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.ItemDropEntry;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonskyblock.pokemon.RareDrops;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/** Voltorbe de Hisui lâche toujours 2 à 4 Noigrumes rouges ; le Voltorbe normal ne change pas. */
public class ApricornGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void hisuianVoltorbAlwaysDropsTwoToFourApricorns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PokemonEntity hisuian = PokemonProperties.Companion.parse("voltorb hisuian level=20").createEntity(level, null);
        PokemonEntity kanto = PokemonProperties.Companion.parse("voltorb level=20").createEntity(level, null);
        helper.assertTrue(RareDrops.isHisuianVoltorb(hisuian), "Voltorbe de Hisui non reconnu");
        helper.assertFalse(RareDrops.isHisuianVoltorb(kanto), "le Voltorbe normal ne doit pas changer");
        for (int i = 0; i < 50; i++) {
            List<DropEntry> drops = new java.util.ArrayList<>(hisuian.getPokemon().getForm().getDrops().getDrops(
                    hisuian.getPokemon().getForm().getDrops().getAmount(), hisuian.getPokemon()));
            RareDrops.guaranteeApricorns(drops);
            List<ItemDropEntry> apricorns = drops.stream().filter(ItemDropEntry.class::isInstance).map(ItemDropEntry.class::cast)
                    .filter(drop -> drop.getItem().getPath().equals("red_apricorn")).toList();
            helper.assertTrue(apricorns.size() == 1, "une seule ligne de Noigrumes attendue");
            helper.assertTrue(apricorns.getFirst().getQuantityRange().getFirst() == 2
                    && apricorns.getFirst().getQuantityRange().getLast() == 4, "2 à 4 Noigrumes attendus");
        }
        helper.succeed();
    }
}

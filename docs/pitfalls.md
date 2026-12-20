# Pièges connus (à lire avant de coder)

- **Cobblemon ne fait rien apparaître à moins de 16 blocs du joueur** (`minimumSpawningZoneDistanceFromPlayer`, config Cobblemon). Sur une île, rien n'apparaît. Le mod baisse la valeur dans les mondes One Block (`StartingIsland`).
- **Lave sur Limagma/Volcaropod/Chamallot/Camérupt** : interaction native de Cobblemon (`data/cobblemon/pokemon_interactions/*.json`, Pokémon possédé). Ne pas la recoder : on surcharge le JSON (recharge 6000 ticks).
- **Cobblemon 1.8 en dev** : il faut GraalVM en `localRuntime` (sinon le jeu se fige au chargement, `NoClassDefFoundError: org/graalvm/polyglot/HostAccess`).
- **Serveur de dev** : icu4j (bibliothèque client de Minecraft) est retiré par Loom ; GraalVM en a besoin → `devServerExtra` dans build.gradle. Testé par `tools/ci/server-smoke.sh` en CI.
- **Le générateur vide ne produit qu'un seul biome** (le climat est nul hors `NoiseBasedChunkGenerator`) : tout le monde est en `minecraft:river`. Les apparitions passent par le biome tiré au hasard (`AnyBiomeSpawning`), pas par le vrai biome.
- **`SpawnablePosition.biomeHolder`** est un `by lazy` Kotlin : le mixin sur `getBiomeHolder()` marche (vérifié en jeu).
- **Fonctions Kotlin de Cobblemon depuis Java** : compagnon → `PokemonProperties.Companion.parse(...)` ; paramètres par défaut non générés → les passer tous (`createEntity(level, null)`) ; observables → `subscribe(Priority.NORMAL, e -> { ...; return Unit.INSTANCE; })`.
- **Ne jamais recompiler pendant qu'un jeu de test tourne** (jar verrouillé sous Windows, crash).
- **Le faisceau de balise** ne se voit que dans la distance d'affichage du joueur.
- Noms français des Pokémon : vérifier (ex. Lewsor = Elgyem, Neitram = Beheeyem).

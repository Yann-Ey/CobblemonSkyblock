# Pièges connus (à lire avant de coder)

- **Cobblemon ne fait rien apparaître à moins de 16 blocs du joueur** (`minimumSpawningZoneDistanceFromPlayer`, config Cobblemon). Sur une île, rien n'apparaît. Le mod baisse la valeur dans les mondes One Block (`StartingIsland`).
- **Cobblemon ne fait rien apparaître à moins de 8 blocs d'un être vivant autre que le joueur visé** (`minimumDistanceBetweenEntities`) : sur un seul bloc, un Pokémon sorti ou un ami bloquait tout. `SpawnRoom` ne compte plus les joueurs ni leurs Pokémon ; un sauvage bloque toujours.
- **Lave sur Limagma/Volcaropod/Chamallot/Camérupt** : interaction native de Cobblemon (`data/cobblemon/pokemon_interactions/*.json`, Pokémon possédé). Ne pas la recoder : on surcharge le JSON (recharge 6000 ticks).
- **Cobblemon 1.8 en dev** : il faut GraalVM en `localRuntime` (sinon le jeu se fige au chargement, `NoClassDefFoundError: org/graalvm/polyglot/HostAccess`).
- **Serveur de dev** : icu4j (bibliothèque client de Minecraft) est retiré par Loom ; GraalVM en a besoin → `devServerExtra` dans build.gradle. Testé par `tools/ci/server-smoke.sh` en CI.
- **Le générateur vide ne produit qu'un seul biome** (le climat est nul hors `NoiseBasedChunkGenerator`) : tout le monde est en `minecraft:river`. Les apparitions passent par le biome tiré au hasard (`AnyBiomeSpawning`), pas par le vrai biome.
- **`SpawnablePosition.biomeHolder`** est un `by lazy` Kotlin : le mixin sur `getBiomeHolder()` marche (vérifié en jeu).
- **Fonctions Kotlin de Cobblemon depuis Java** : compagnon → `PokemonProperties.Companion.parse(...)` ; paramètres par défaut non générés → les passer tous (`createEntity(level, null)`) ; observables → `subscribe(Priority.NORMAL, e -> { ...; return Unit.INSTANCE; })`.
- **Ne jamais recompiler pendant qu'un jeu de test tourne** (jar verrouillé sous Windows, crash).
- Noms français des Pokémon : vérifier (ex. Lewsor = Elgyem, Neitram = Beheeyem).
- **`implemented: true` dans les sources Cobblemon ≠ modèle livré** : Cobblemon 1.8.4 n'a pas de modèle pour Deoxys et Heatran. Toujours vérifier `assets/cobblemon/bedrock/pokemon/models/<n°>_<nom>/` dans le jar. Modèles fournis par Complete Cobblemon Collection.
- **Faisceau de balise : 256 blocs maximum** (distance de rendu codée en dur dans le jeu). Météorite à 110 blocs et 9 balises (faisceau de 3 blocs) : à 180 blocs un faisceau de 1 bloc fait moins d'un pixel.
- **Un défenseur introuvable n'est pas forcément vaincu** : il peut être dans un chunk déchargé (`areEntitiesLoaded`).
- **GameTest** : deux tests qui touchent le même état global (portail, météorite) doivent avoir des `batch` différents, sinon ils tournent en même temps et se marchent dessus.
- **Pokémon volant créé par le mod** : il peut cesser de voler et tomber dans le vide → `setBehaviourFlag(FLYING, true)` + un sol sous lui + remise en place s'il tombe.

## Méga-Évolution d'un Pokémon sauvage (2026-12-21)
`MegaGimmick.megaEvolveInBattle` ne change que le **modèle** : Showdown garde le Rayquaza normal (Air Lock, stats normales). La vraie Méga passe par Showdown : le Pokémon doit pouvoir méga-évoluer (Rayquaza : connaître **Draco-Ascension**) et son camp doit envoyer le choix `move N mega`. L'IA de Cobblemon n'utilise jamais les gimmicks → `BattleActorMixin` ajoute `gimmickID = "mega"` à la première attaque de Rayquaza.

## Mixin client sans refmap = crash dans le vrai jeu (2026-12-21)
Avec `splitEnvironmentSourceSets`, Loom écrit un refmap par source set (`client-<nom>-refmap.json`). Un mixin client déclaré dans la config du source set main utilise le refmap main, où il n'est pas : le jeu de test marche (noms lisibles), le vrai jeu plante. Les mixins client vont dans `src/client/resources/cobblemonskyblock.client.mixins.json`. `tools/ci/check_jar.py` le vérifie dans la CI. Toujours tester le .jar final dans un vrai profil avant tournage.
- **GameTest, dimension Espace** : le serveur de test ne charge que les dimensions de base (`getLevel(SpacePortal.SPACE)` vaut `null`). Tester la logique de l'Espace en JUnit, dans une fonction pure.
- **GameTest, monde gardé** : le monde de `build/gametest` survivait d'un essai à l'autre, et « Heatran déjà sorti » faisait échouer le deuxième. `build.gradle` l'efface maintenant avant chaque lancement.
- **Complete Cobblemon Collection 1.8.4 peut fermer le jeu** : certains modèles citent des animations absentes (vu avec Arceus, à son premier clignement d'yeux ; Heatran et une quarantaine d'autres ont le même défaut dans leurs fichiers). `MissingAnimationMixin` (client, repris de CobblemonAlchemy) joue l'animation du même nom si elle existe ailleurs, sinon rien.
- **Standard Skyblock (standard-skyblock-2.0.4) pose une île au départ de chaque monde neuf**, par-dessus le bloc unique. Un preflight vert et un journal sans erreur ne suffisent pas : regarder les blocs autour du départ.
- **Distant Horizons verrouille `DistantHorizons.sqlite-shm` sous Windows** : `/oneblock sauvegarde` s'arrêtait à ce fichier (8 fichiers copiés sur 374, vu le 2026-12-24). `WorldBackup` laisse de côté sa base, qu'il recalcule, et un fichier illisible n'arrête plus la copie : le message dit alors « Sauvegarde incomplète ».

## Enregistrement toutes les 30 s (2026-12-25)
- Minecraft n'enregistre les joueurs que toutes les 5 min, mais les blocs et coffres en continu. `PlayerSaves` enregistre donc les joueurs et la progression toutes les 30 s, comme Cobblemon ses équipes.
- Les fichiers sont écrits hors du fil du jeu : sur le PC de Yann, `PlayerList.saveAll()` y prenait 41 ms en général, une fois 1,1 s. Attendre la fin de l'écriture (`writing.join()`) avant que Minecraft n'écrive les mêmes.
- Ne pas appeler `saveEverything` à la place : il réécrit aussi les entités et les chunks.
- En solo, l'inventaire de l'hôte est relu dans `level.dat`, pas dans `playerdata`.
- Restent à 5 min : succès, statistiques, objets posés au sol et autres entités. Mettre le jeu en pause en solo enregistre tout.

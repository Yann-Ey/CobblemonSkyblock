# Cahier de tests — Cobblemon One Block

Règle : un test est **OK** seulement avec une preuve (capture d'écran ou ligne de log). Sinon il est **KO** ou **NON TESTÉ**.
Chaque test donne : résultat, preuve, extrait de log exact en cas d'erreur.
Jeu de test : `gradlew runClient`, Java 21, `run\config\cobblemonskyblock\temple.nbt` présent, YAMC dans `run\mods`.
Monde neuf de type « One Block Cobblemon » à chaque série. Ne jamais recompiler pendant que le jeu tourne.

## Série A — Départ (Gemini)
- A1. Création du monde : type « One Block Cobblemon » choisi d'office, **pas** d'avertissement « fonctionnalités expérimentales ».
- A2. Monde vide, un bloc d'herbe en 0,64,0, joueur debout dessus.
- A3. 10 Poké Balls à la 1re connexion, pas de second kit après déco/reco.
- A4. Mort volontaire (`/kill`) : réapparition **sur** le bloc (0,65,0), pas à côté.
- A5. Apparitions sur une île de **3x3** blocs, joueur au centre : au moins 1 Pokémon en 3 min (`/time set day`). Noter espèces et temps.
- A6. Variété : sur 10 min, au moins 5 espèces de « biomes » différents.
- A7. Niveaux : aucun Pokémon sauvage au-dessus de 25 dans l'Overworld (`/pokespawn magcargo` exclu : spawn forcé). Vérifier sur 10 apparitions naturelles.
- A8. Lave : capturer un Limagma, seau vide dessus → seau de lave ; 2e essai immédiat refusé ; marche à nouveau après 5 min.
- A9. Magicarpe : en vaincre ~40 (`/pokespawn magikarp` + combat) → le modèle de Poké Canne tombe au moins une fois (5 %).

## Série B — Nether et temple (Claude)
- B1. Portail du Nether construit à la main (lave + eau) : arrivée avec un bloc de netherrack collé à la plateforme.
- B2. Apparitions de Pokémon du Nether sur une île de 3x3 netherrack, niveaux ≤ 45.
- B3. Œil de l'Ender lancé depuis l'île → vole dans la direction du temple (comparer avec `/oneblock temple tp`).
- B4. `/oneblock temple` : temple complet en moins de 30 s, **TPS stable** (pas de gel > 1 s), log « Temple terminé ».
- B5. Sans `/oneblock temple` : en volant vers le temple, il se construit à l'approche sans gel.
- B6. Le portail de l'Espace (12 cadres) est au sommet du temple, accessible, pas dans un mur.
- B7. Quitter/relancer le monde pendant la construction du temple → reprend où il en était, pas de doublon.

## Série C — Espace et fin (Gemini puis Claude en contre-test)
- C1. 12 yeux dans les cadres → message + vague de 6 Pokémon de l'espace + barre de boss violette.
- C2. Vaincre/capturer les 6 → barre disparaît, surface étoilée 3x3 s'ouvre (texture animée).
- C3. Entrer dans le portail → Espace : ciel noir, plateforme end stone/purpur, pas de dégâts de chute.
- C4. Météorite visible (Z=450), particules violettes de loin.
- C5. `/oneblock faisceau` → faisceau violet visible depuis la plateforme (distance d'affichage ≥ 32).
- C6. Casser l'améthyste du cœur → son + particules + Deoxys (modèle Cobblemon 1.8.4, niveau 80) + message.
- C7. Combat contre Deoxys lançable et capture possible.

## Série D — Robustesse (les deux)
- D1. Aucune exception venant de `cobblemonskyblock` dans `latest.log` sur toute la session.
- D2. Monde **normal** (pas One Block) avec le mod : rien ne change (pas de bloc posé, pas de temple, apparitions normales, distance Cobblemon à 16).
- D3. Perf : F3, TPS/MSPT avant et pendant la construction du temple.

## Relecture croisée
- Gemini relit la PR (`tools\gemini-review.ps1 1`) et poste son avis sur GitHub.
- Claude contre-teste au moins 3 tests marqués OK par Gemini, au hasard. Un écart = la série entière est refaite.

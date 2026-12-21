# Cobblemon One Block — fiche de conception

Mod Fabric (Minecraft 1.21.1, Cobblemon 1.7.x) pour une vidéo YouTube de Yann, en solo.
Inspiré de « ACTUAL Cobblemon One Block » (youtu.be/FZRLeyJqSd0), en plus long et avec une vraie fin.

## Principes (décidés par Yann)

- **Tout est aléatoire.** Aucun événement scripté, aucun objectif imposé, aucune équipe obligatoire : Yann gère le rythme au montage. Seules exceptions : la défense du portail de l'Espace et les boss.
- **Pas de filet** : tomber dans le vide = perdre ce qu'on porte.
- **Les drops de Cobblemon restent ceux de base.** On n'ajoute que ce qui manque pour avancer (la lave).
- **Tous les Pokémon peuvent apparaître sur l'île**, quel que soit le biome réel (sinon on peut être bloqué dans un biome pauvre). Les autres conditions de Cobblemon restent (eau, nuit, lumière, bloc sous les pieds).
- Interface et décors : vrai style Minecraft / Pokémon, pas « IA ».

## Déroulé de la partie

### 1. Le bloc (Overworld vide)
- Départ sur **un bloc d'herbe** au-dessus du vide, **10 Poké Balls**, un sac (mod à choisir), **choix du starter** (écran normal de Cobblemon).
- L'île grandit avec les drops des Pokémon (terre de Rototaupe/Drilbur, pousses de Tortipouss/Grainipiot, laine de Wattouat…).
- Chemin vers le Nether :
  - **fer** : Pokémon Acier (Archéomire, Tic, Magnéti…). Galekid/Aron exige du minerai de fer à côté : impossible sur l'île.
  - **silex** : gravier de Racaillou/Geodude (à l'air libre dans les biomes de montagne, partout sous un toit) ; Tarinor/Nosepass (silex) seulement sous un toit.
  - **terre** : Rototaupe/Drilbur, **seulement sous un toit** (lumière du ciel 0-7). Progression : pousse → arbre → planches → toit → terre.
  - **lave** (validé par Yann) : **seau vide sur Limagma/Slugma ou Volcaropod/Magcargo = seau de lave**, recharge ≈ 5 min par Pokémon. Ils apparaissent dans tout l'Overworld (poids 1,8 et 0,2, donc assez rares).
  - **obsidienne** : pas de drop ajouté. Lave + eau = obsidienne, comme en vanilla.
  - **eau** : chaudron qui se remplit sous la pluie (vanilla).

### 2. Le Nether (vide aussi)
- À l'arrivée : **un seul bloc de netherrack** à côté du portail.
- Tous les Pokémon du Nether peuvent apparaître (tirage parmi tous les biomes du Nether).
- **Poudre de blaze** (Salamèche, Feunnec, Heatran…) et **perles de l'Ender** (Tarsal, Terhal, Spoink, Neitram…) viennent des drops de base.
- **Boss du Nether : Heatran** (combat Cobblemon avec barre de boss). ⚠ Cobblemon 1.8.4 a le modèle de Rayquaza mais **pas** ceux de Heatran et Deoxys (vérifié dans le jar, trouvé par la relecture de Gemini) : add-on **Complete Cobblemon Collection (compat Myths and Legends) 1.8.4** requis dans le modpack. Il n'ajoute pas d'apparition sauvage de Deoxys/Heatran.

### 3. Le temple céleste
- Les yeux de l'Ender mènent au **Greek Sky Temple** (map d'Ekenz, 141×163×144, non redistribuable : reste sur le PC, collé par le mod loin dans le vide). Pokémon volant nécessaire.
- Au centre : **le portail de l'Espace**, activé avec des yeux de l'Ender.
- **Défense du portail** : pendant la charge, une vague de **Pokémon de l'espace** (Mélofée, Séléroc, Solaroc, Neitram/Elgyem, Archéomire, Stari, Terhal…).

### 4. L'Espace (nouvelle dimension)
- Ciel noir étoilé, vide, une plateforme d'arrivée. Pokémon de l'espace qui y apparaissent.
- **Rayquaza niveau 80** : combat Cobblemon. En cours de combat il **méga-évolue** (Mega Showdown) ; Yann doit **capturer Méga-Rayquaza** (à vérifier : garder la forme Méga après capture).

### 5. Fin : Deoxys
- Après la capture, un **faisceau violet** (type balise) apparaît au loin.
- Il part d'une **météorite** flottante (construite par Claude, en blocs) au **contour violet lumineux** (effet surbrillance) avec des particules.
- **Deoxys** est dedans (comme Rayquaza puis Deoxys dans Rubis Oméga / Saphir Alpha). Capture = fin de la vidéo. ⚠ Deoxys n'a pas de modèle dans Cobblemon 1.7 : add-on nécessaire (Myths and Legends l'ajoute).

## Technique (déjà en place dans le code)
- Générateur de monde **vide qui garde les biomes** (`world/VoidChunkGenerator`) ; type de monde « One Block Cobblemon ».
- Biome tiré au hasard à chaque tentative d'apparition de Cobblemon (`spawning/AnyBiomeSpawning` + mixin).
- Bloc de départ posé une seule fois, kit donné une seule fois, bloc de netherrack à la 1re arrivée dans le Nether.
- Dimension `cobblemonskyblock:espace` (nuit permanente, ciel noir, biome dans les tags « espace » de Cobblemon).
- Réglages dans `config/cobblemonskyblock.json`.

## À faire (ordre)
1. Base (fait, en PR) — 2. Seau de lave sur Limagma/Volcaropod + équilibrage des apparitions — 3. Temple collé + yeux de l'Ender — 4. Portail de l'Espace + défense — 5. Heatran — 6. Rayquaza / Méga — 7. Météorite, faisceau, Deoxys.
Grosses parties : Claude. Petites (textes, réglages, commandes de test, effets) : Gemini.

## Ressources : audit (Cobblemon 1.7.2, apparitions aléatoires par biome)
- Faciles : fer (20 Pokémon), charbon (37), ficelle, cuir, os, plumes, sable, graines, blé, pousses (Grainipiot, Tortipouss), perles de l'Ender (20), poudre de blaze (20), slime, argile, œufs, redstone (Élekid), or (Miaouss), émeraude, diamant (Ténéfix, Strassie), cactus.
- Sous un toit seulement : terre (Rototaupe), silex direct (Tarinor).
- Rares : bûches directes (Dodoala seul ; sinon arbres), poudre à canon (Voltorbe), cuivre (Charbourin).
- **Introuvables** : lapis (pas d'enchantement), glowstone, quartz, verrue du Nether (pas de potions), canne à sucre (pas de papier/livres). Pas nécessaires pour finir : à décider avec Yann.

## Apparitions : audit complet (Cobblemon 1.7.2, 823 espèces avec apparition)
- 597 apparaissent à l'air libre n'importe où (biome tiré au hasard) ; 90 demandent juste d'attendre (nuit, pluie, lune).
- 49 seulement **sous un toit** (Rototaupe, Tarinor, fossiles Kabuto/Amonita/Ptéra, Solochi, Grindur, Mysdibule…).
- 55 seulement **dans l'eau** (bassin : 2 seaux d'eau = source infinie) : Magicarpe, Minidraco, Lokhlass…
- Blocs à poser à côté : eau (Carapuce, Coiffeton), fleurs (Apitrini, Flabébé), paratonnerre (Magnéti, Statitik, Posipi), sable sous les pieds (Tiboudet), PC (Porygon), lave/magma (Magby, Griknot), gâteau/canne à sucre (Crèmy).
- **Pêche** (8 espèces seulement par la pêche, + Barpau en slime chunk) : la Poké Canne demande un modèle de forge introuvable sur l'île → bloqué.
- **Bloqués** : Galekid/Aron (minerai de fer), Forgerette/Mordudor/Poltchageist (structures), Barpau/Milobellus (pêche).
- **77 Pokémon normaux sans aucune apparition** (+ tous les légendaires) : Charbi, Skitty, Blizzi, Chenipotte, Rocabot, Moufouette, Pawmi… Seulement par évolution, ou jamais.

## Équilibrage validé par Yann (2026-12-20)
- Pokémon clés x2 (config `keyPokemon`) : Limagma, Volcaropod, Racaillou, Rototaupe, Tarinor, Galekid, Archéomire, Magnéti, Monorpale, Fermite, Grindur.
- Niveau max des sauvages : 25 dans l'Overworld, 45 dans le Nether, pas de plafond dans l'Espace (config `levelCaps`).
- Galekid : apparition normale ajoutée sans minerai de fer (spawn_pool_world/aron.json).
- Modèle de Poké Canne : 5 % sur Magicarpe vaincu (config `magikarpRodTemplateChance`).
- Pas de Pokédex complet visé : on n'ajoute rien pour les 77 oubliés, Forgerette, lapis, etc.

## Validé par Yann (2026-12-20, soir)
- Temple à 1 500 blocs, Y 120, posé par paquets ; **pré-génération** avant le tournage avec `/oneblock temple` (`/oneblock temple tp` pour vérifier). Fichier : `config/cobblemonskyblock/temple.nbt`.
- Portail de l'Espace : cadre violet/améthyste + surface noire étoilée, activé avec les yeux de l'Ender.
- Espace : ciel noir étoilé, plateforme d'arrivée (end stone + purpur).
- Météorite : boule générée (obsidienne pleureuse, améthyste, magma), contour violet lumineux, particules, balise vanilla + verre violet pour le faisceau. Deoxys sort quand on casse le cristal violet au cœur (combat + barre de boss, capturable).
- Heatran sort d'une flaque de lave dans le Nether. **Déclencheur choisi par Yann (21/12)** : quand il est dans le Nether avec les 12 yeux de l'Ender sur lui (tout pour l'Espace), un bassin de lave se creuse près de lui → 5 s de bouillonnement → Heatran niv. 50 (config `heatranEnderEyes`, `heatranProperties`, `heatranEmergeTicks`).

## Retours de Yann sur les captures (2026-12-21, 00:28)
- Portail de l'Espace **dans** le temple, plus au sommet : le mod cherche la plus grande salle couverte (sol 5x5, 5 blocs d'air, toit) près du centre. `/oneblock temple portail` le déplace dans un monde déjà fait. Si aucune salle ne convient : sommet, comme avant.
- Météorite agrandie (rayon 22 au lieu de 11) avec une **grotte intérieure** de 12 blocs de rayon pour le combat contre Deoxys : sol d'obsidienne pleureuse, grappes d'améthyste au plafond, tunnel d'entrée côté plateforme, faisceau qui traverse la grotte.
- Arène de Rayquaza reliée à la plateforme par un pont de 3 blocs, plus grande (rayon 8) et avec un rebord (on ne tombe plus en reculant).
- 2026-12-21 00:45, choix de Yann (carte) : **Pokémon de l'Espace niveau 55-65** pour s'entraîner avant Rayquaza (13 espèces « spatiales », `data/cobblemonskyblock/spawn_pool_world/espace.json`) + 6 petits astéroïdes autour de la plateforme pour qu'ils aient de la place. Calcul : passer de 45 à 70 demande ~270 combats contre des niv. 45, ~140 contre des niv. 60.
- 2026-12-21 08:13, Yann : décor autour du portail (estrade purpur/obsidienne pleureuse, 4 colonnes avec barres de l'End, améthyste, particules) ; faisceau de la météorite dessiné par le mod, sans balises (bloc invisible + rendu client, ~2 blocs de large) ; lueur violette sur la surface de la météorite (avant : dans la roche, invisible de près).
- 2026-12-21 10:50 : mesure en jeu sur Cobblemon 1.8.4 (100 apparitions sur une île 9x9) : **aucune source de lave ni de bois** (Limagma/Volcaropod n'apparaissent plus qu'à la surface de la lave, Tortipouss est ultra-rare). Corrigé comme Galekid, par des apparitions ajoutées (`spawn_pool_world/lave.json`, `bois.json`, `pierre.json`) : Poids recalés sur la mesure (202 apparitions : poids 4,5 x2 = 0,5 % seulement) : Limagma 36, Volcaropod 4, Tortipouss 72, Charbi 36, Onix 18, Galekid 36 (Limagma, Volcaropod et Galekid comptent double comme Pokémon clés). Zone d'apparition de Cobblemon limitée à 10 blocs du joueur (`maximumSpawnDistance`) : 0,07 → 2,9 apparitions par minute.
- 2026-12-21 11:45 : vrai début de partie mesuré : 1 fer en 17 min (Galekid 0,5 fer brut, ~3 %). Galekid passé à 72 et Lairon ajouté (18, 0-2 fer brut) : ~10 fer (seau + chaudron) en ~75 min sur une île 9x9 au lieu de ~3 h.
- 2026-12-21 12:10 : les Poké Balls ne se refaisaient pas (Noigrume rouge : seulement Voltorbe de Hisui, qui exige des Noigrumes à côté ; cuivre : Nodulithe, seulement sous terre). Ajoutés sur l'île : Voltorbe de Hisui (18, Noigrume rouge à planter) et Nodulithe (36, cuivre brut). Recette : 4 Noigrumes rouges + 1 lingot de cuivre = 4 Poké Balls.
- 2026-12-21 13:28, choix de Yann (carte) : départ à 1 seul bloc sans aide, mais **pas de Phantoms** dans un monde One Block (doInsomnia false, `disablePhantoms`).
- 2026-12-21 13:40 : sur 1 bloc, le premier arbre poussait dans le joueur et l'éjectait dans le vide (mesuré). Correction `world/StuckRescue` : un joueur coincé dans un bloc plein est remonté sur le premier endroit libre au-dessus (le haut de l'arbre).
- 2026-12-21 15:00 : vrai début (4 h) bloqué sans pierre ; sur une île en planches, 10x moins d'apparitions (le préréglage « natural » de Cobblemon ne compte pas les planches). Ajouté au tag `cobblemon:natural` : planches, bûches, dalles de bois, pierre taillée. Onix 18 → 54, Voltorbe de Hisui 18 → 36. Sauvetage : d'abord une place libre sur l'île à côté (rayon 3, pas sur les feuilles), sinon en haut de l'arbre.
- 2026-12-21 16:00 : sur 1 bloc, les Pokémon apparaissent dans la case du joueur ; on les touche en sautant, mais la Ball rebondissait hors du bloc et la capture tombait dans le vide. `world/CatchSafety` : une Ball en capture sans sol sous elle (3 blocs) reste en l'air et tremble sur place.
- 2026-12-21 16:10 : Ball figée dès qu'elle touche (5/5 restent en l'air) ; un Pokémon qui se libère est remis là où la Ball l'avait touché (il réapparaissait à ~2 blocs, dans le vide).
- 2026-12-21 16:50 : vrai début (S33) : 3 pierres en 101 min sur 8 pour le four. Onix 54 → 108 et Dolman (Stonjourner, 2 pierres) ajouté à 36 : ~8 pierres en ~40 min visées.
- 21/12 : Onix (2×4) et Dolman (3×4) n'apparaissaient presque jamais sur l'île : Cobblemon exige une grande zone d'air libre autour de leur boîte (AreaSpawnablePosition.hasSpace). `width: 1` et `height: 2` dans pierre.json lèvent ce filtre. Rappel : Racaillou lâche du gravier, pas de pierre ; seuls Onix et Dolman donnent de la pierre. Attention : /kill ne fait tomber AUCUN drop (vérifié en jeu) ; tester avec des dégâts du joueur.
- 21/12 : un Onix (ou un Aron) qui apparaît sur la case du joueur le poussait dans le vide au départ, et de nouveau à chaque réapparition (test S35). Mixin `EntityPushMixin` : un Pokémon et un joueur ne se poussent plus.
- 21/12 (Yann) : la poussée des Pokémon est GARDÉE (une chute peut faire un gag ; s'accroupir protège du bord). EntityPushMixin retiré.
- 21/12 (choix de Yann) : un Pokémon sauvage qui reste 3 min collé au joueur (1,5 bloc), hors combat/capture, disparaît dans un nuage (SquatterRemoval, config `squatterDespawnSeconds`, 0 = off). Les boss (persistants) ne sont jamais retirés. Rythme d'apparition inchangé.
- 21/12 : plus d'apparition sur les feuilles en One Block (poids 0 dans SpawnablePositionMixin). Test S36 : avec l'arbre, Burmy 36/254, Onix 0, 0 pierre en 4 h, drops restés sur la canopée puis perdus dans le vide.
- 21/12 (Yann) : apparitions sur les feuilles GARDÉES (il casse les feuilles pour récupérer les drops). Correctif 0a34819 annulé.
- 21/12 22:06 (choix de Yann) : Racaillou et Nodulithe lâchent aussi 1-2 pierres (cobblestone) en One Block (RareDrops). Test S37 : 0 pierre en 2 h sans ça.

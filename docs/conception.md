# Cobblemon One Block — fiche de conception

Mod Fabric (Minecraft 1.21.1, Cobblemon 1.7.x) pour une vidéo YouTube de Yann, en solo.
Inspiré de « ACTUAL Cobblemon One Block » (youtu.be/FZRLeyJqSd0), en plus long et avec une vraie fin.

## Principes (décidés par Yann)

- **Tout est aléatoire.** Aucun événement scripté, aucun objectif imposé, aucune équipe obligatoire : Yann gère le rythme au montage. Seules exceptions : la défense du portail de l'Espace et les boss.
- **Pas de filet** : tomber dans le vide = perdre ce qu'on porte.
- **Les drops de Cobblemon restent ceux de base.** On n'ajoute que ce qui manque pour avancer (obsidienne, lave, apparition de Charbi).
- **Tous les Pokémon peuvent apparaître sur l'île**, quel que soit le biome réel (sinon on peut être bloqué dans un biome pauvre). Les autres conditions de Cobblemon restent (eau, nuit, lumière, bloc sous les pieds).
- Interface et décors : vrai style Minecraft / Pokémon, pas « IA ».

## Déroulé de la partie

### 1. Le bloc (Overworld vide)
- Départ sur **un bloc d'herbe** au-dessus du vide, **10 Poké Balls**, un sac (mod à choisir), **choix du starter** (écran normal de Cobblemon).
- L'île grandit avec les drops des Pokémon (terre de Rototaupe/Drilbur, pousses de Tortipouss/Grainipiot, laine de Wattouat…).
- Chemin vers le Nether :
  - **fer** : Pokémon Acier (Archéomire, Tic, Magnéti…). Galekid/Aron exige du minerai de fer à côté : impossible sur l'île.
  - **silex** : Tarinor/Nosepass (silex) ou Racaillou/Geodude (gravier). Ils n'apparaissent **que sans ciel au-dessus** (lumière du ciel 0-7) : il faut un toit.
  - **obsidienne** : **ajoutée** aux drops de Charbi / Wagomine / Monthracite (petite chance). **Charbi n'a aucune apparition dans Cobblemon de base : on lui en ajoute une**, assez fréquente.
  - **lave** (facultative, pour un générateur de pierre) : **seau vide sur Limagma ou Volcaropod = seau de lave**, avec un temps de recharge (≈ 5 min par Pokémon). À valider par Yann.
  - **eau** : chaudron qui se remplit sous la pluie (vanilla).

### 2. Le Nether (vide aussi)
- À l'arrivée : **un seul bloc de netherrack** à côté du portail.
- Tous les Pokémon du Nether peuvent apparaître (tirage parmi tous les biomes du Nether).
- **Poudre de blaze** (Salamèche, Feunnec, Heatran…) et **perles de l'Ender** (Tarsal, Terhal, Spoink, Neitram…) viennent des drops de base.
- **Boss du Nether : Heatran** (combat Cobblemon avec barre de boss). ⚠ Heatran n'a pas de modèle dans Cobblemon 1.7 : add-on nécessaire (Myths and Legends ou autre), à vérifier.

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
1. Base (fait, en PR) — 2. Drops/apparitions ajoutés (Charbi, obsidienne, lave) — 3. Temple collé + yeux de l'Ender — 4. Portail de l'Espace + défense — 5. Heatran — 6. Rayquaza / Méga — 7. Météorite, faisceau, Deoxys.
Grosses parties : Claude. Petites (textes, réglages, commandes de test, effets) : Gemini.

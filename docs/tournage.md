# Fiche de tournage — Cobblemon One Block

À relire 10 minutes avant d'appuyer sur « enregistrer ».

## 1. La veille (préparation, ~15 min)
1. Fichier du temple en place : `config/cobblemonskyblock/temple.nbt` (copie de la map, jamais dans Git).
2. Créer le monde : **Autres options → Type de monde → One Block Cobblemon** (avertissement « expérimental » normal pour un monde moddé : Continuer).
3. Dans le monde : `/oneblock temple` puis attendre le message de fin (quelques secondes), `/oneblock temple tp` pour vérifier, puis revenir au bloc (`/tp @s 0 65 0`).
4. **Ne pas** aller dans l'Espace dans ce monde (la météorite se crée au 1er passage : il faut qu'elle soit neuve pour la vidéo).
5. `/oneblock menu` : tous les réglages, plus les boutons Vérifier (preflight) et Copie (sauvegarde).
6. `/oneblock sauvegarde` : copie de secours du monde prêt (dans `backups/`).

## 2. Juste avant de tourner (2 min)
1. `/oneblock preflight` : toutes les lignes doivent être **vertes**.
2. Mode survie, difficulté voulue, `/gamerule` éventuels.
3. Inventaire de départ : 10 Poké Balls (kit automatique au premier arrivage).

## 3. Pendant le tournage
- Avant chaque gros moment (portail, combat de Rayquaza, Deoxys) : `/oneblock sauvegarde` (aucun gel, ~quelques secondes).
- Plans de secours si un imprévu ruine une prise (à couper au montage) :
  - `/oneblock debug declencher heatran` (dans le Nether) : bassin de lave à 5 blocs devant soi + Heatran ;
  - `/oneblock debug declencher defense` : relance la vague de défense du portail ;
  - `/oneblock debug declencher ouvrir` : ouvre le portail sans combat ;
  - `/oneblock faisceau` : allume le faisceau de la météorite ;
  - `/oneblock debug declencher deoxys` : fait sortir Deoxys.
- Touche **H** : cache ou remontre tout l'affichage du mod (à changer dans les options de Minecraft).
- `/oneblock debug declencher pantheon` : montre l'écran de fin.
- Jamais `/oneblock debug seed …` pendant un vrai tournage (le hasard serait figé) : le preflight le vérifie.

## 4. Les étapes de la vidéo
1. **Le bloc** : un bloc d'herbe, les biomes changent au hasard, Pokémon de tous les biomes (niveau max 25). Lave : seau vide sur Limagma/Volcaropod (5 min de recharge).
2. **Le Nether** : un seul bloc de netherrack, Pokémon du Nether (niveau max 45). Boss : dès que tu es dans le Nether avec **les 12 yeux de l'Ender sur toi** (tout pour l'Espace), un bassin de lave se creuse près de toi, bouillonne 5 s, puis **Heatran** (niv. 50, barre de boss orange) en sort. Capturable. Une seule fois par monde.
3. **Le temple** : à 1 500 blocs, direction au hasard ; les yeux de l'Ender y mènent. Il faut un Pokémon volant.
4. **Le portail** : 12 yeux de l'Ender → vague de Pokémon de l'espace (barre violette) → le portail étoilé s'ouvre.
5. **L'Espace** : ~10 s après l'arrivée, Rayquaza (niv. 80, barre verte) descend au-dessus de son îlot flottant, à 24 blocs devant la plateforme. Il méga-évolue 3 s après le début du combat (Mega Showdown). Sa capture allume un large faisceau violet vers la météorite (à ~110 blocs). Le cristal résiste tant que le faisceau est éteint. Casser le cristal : Deoxys (barre de boss), capturable. Sa capture affiche le Panthéon.

## 5. En cas de crash
- Relancer le jeu : tout est sauvegardé (portail, défenseurs restants, temple en cours, météorite).
- Si le monde est abîmé : restaurer le dernier dossier `backups/oneblock-<date>` dans `saves/`.

# Règles communes à tous les agents (Claude, Gemini, futurs agents)

Source de vérité unique, versionnée dans Git. **Aucune règle technique ni décision ne doit vivre seulement dans la mémoire d'un agent** : si c'est utile au prochain, c'est écrit ici, dans `docs/pitfalls.md` ou dans `docs/decisions.md`.

## Rôles
- **Yann** : idée, direction artistique, équilibrage, validations. Ses décisions sont dans `docs/decisions.md`.
- **Claude** : architecte et orchestrateur strict. Conçoit, code l'infra et les grosses fonctionnalités, découpe en issues, relit, fusionne **uniquement si la CI est verte**.
- **Gemini** : petites fonctionnalités (issues bornées) et relecture antagoniste des PR de Claude, avec preuve obligatoire.
- **La CI** (GitHub Actions) : arbitre impartial. Compilation, parité des traductions, fichiers interdits, périmètre des branches `gemini/*`.

## Stack
Minecraft 1.21.1, Fabric, Java 21, mappings Mojang, Cobblemon 1.8.4 (versions exactes : `gradle.properties`). Conception : `docs/conception.md`. Tests : `docs/tests.md`.

## Règles
- Textes du jeu : toujours une clé dans `fr_fr.json` **et** `en_us.json` (vérifié par la CI).
- Équilibrage : toujours dans la config (`SkyblockConfig`), jamais de nombre magique dans le code.
- Logique de jeu côté serveur. Jamais de classe `net.minecraft.client.*` dans `src/main`.
- Grosses opérations (structures, génération) : par paquets sur plusieurs ticks, jamais de gel.
- Assets non redistribuables (maps téléchargées) : jamais dans Git. Le mod les lit dans `config/cobblemonskyblock/`.
- Toute affirmation sur Minecraft/Fabric/Cobblemon est **vérifiée** (code source, MCP) avant d'être écrite. Sinon : « hypothèse à vérifier ».
- 3 échecs sur la même erreur : on arrête, on écrit le problème dans l'issue/PR avec les logs, on passe à la suite.
- Questions à Yann : regroupées, avec une option par défaut. Les choix réversibles avancent sur le défaut.

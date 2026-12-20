<#
.SYNOPSIS
  Fait relire une PR par Gemini (Antigravity CLI « agy ») et poste sa relecture en commentaire sur la PR.

.DESCRIPTION
  Sert dans les deux sens de l'équipe :
    - Gemini relit les grosses PR codées par Claude (deuxième avis, regard neuf) ;
    - Claude lit ensuite ce commentaire, corrige ce qui est juste et répond sur la PR.
  Gemini ne modifie aucun fichier ici : il lit le diff et donne son avis.

.EXAMPLE
  .\tools\gemini-review.ps1 -Pr 3
#>
param(
    [Parameter(Mandatory = $true)][int]$Pr,
    [string]$Model = ""
)

$ErrorActionPreference = "Stop"

# Windows PowerShell 5.1 casse les accents par défaut : on force l'UTF-8 pour Gemini, git et gh.
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

foreach ($tool in @("gh", "agy")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "Outil manquant : $tool. Voir docs/chaine-ia.md (Installation)."
    }
}

# Le diff et la description de la PR sont donnés à Gemini dans un fichier temporaire,
# pour ne pas dépasser la longueur maximale d'une ligne de commande Windows.

# Sécurité : le dépôt est public. On ne donne jamais à Gemini (qui a tous les droits sur le PC)
# un texte écrit par quelqu'un d'autre que les comptes autorisés (injection de prompt).
$AllowedAuthors = @("Yann-Ey")
$pr = gh pr view $Pr --json title,body,author | ConvertFrom-Json
if ($AllowedAuthors -notcontains $pr.author.login) { throw "PR #$Pr ouverte par $($pr.author.login) : refusée (auteur non autorisé)." }
$diff = gh pr diff $Pr
$context = Join-Path $env:TEMP "gemini-review-$Pr.md"
@"
# PR #$Pr : $($pr.title)

$($pr.body)

## Diff
``````diff
$($diff -join "`n")
``````
"@ | Set-Content -Path $context -Encoding UTF8

$prompt = @"
Tu es relecteur de code pour ce mod Minecraft. Respecte AGENTS.md (règles communes), GEMINI.md, docs/pitfalls.md et docs/conception.md.
Lis le fichier $context (description et diff de la PR #$Pr), puis les fichiers du dépôt si besoin.
Ne modifie AUCUN fichier.
Réponds en français, en Markdown. Chaque remarque suit EXACTEMENT ce format, une par ligne :
- [BLOQUANT|MAJEUR|MINEUR] chemin/fichier.java:ligne — le problème — Preuve : ce que tu as lu (code du dépôt, retour du MCP minecraft-modding/mcmodding avec la signature exacte, fichier de Cobblemon).
Une remarque SANS preuve vérifiée commence par [HYPOTHÈSE À VÉRIFIER] au lieu de la sévérité. N'invente aucune API, aucun nom de Pokémon : vérifie ou marque HYPOTHÈSE.
Sections, dans cet ordre :
## Bugs
## API douteuses
## Conception (écarts avec docs/conception.md et docs/decisions.md)
## Tests limites à ajouter (cas que l'auteur n'a pas pensé à tester : mort pendant l'action, inventaire plein, déconnexion, chunk non chargé, sauvegarde/relance)
Si une section est vide, écris « Rien. ». Ne flatte pas.
"@

$geminiArgs = @("-p", $prompt)
if ($Model) { $geminiArgs += @("-m", $Model) }
$review = (agy @geminiArgs) -join "`n"

$body = "### Relecture Gemini`n`n$review`n`n_Relecture automatique par Gemini (Antigravity CLI). Claude y répond avant fusion._"
$body | gh pr comment $Pr --body-file -
Remove-Item $context -ErrorAction SilentlyContinue
Write-Host "Relecture de Gemini postée sur la PR #$Pr."

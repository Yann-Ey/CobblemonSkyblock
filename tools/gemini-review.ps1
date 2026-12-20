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
$pr = gh pr view $Pr --json title,body | ConvertFrom-Json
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
Tu es relecteur de code pour ce mod Minecraft. Respecte les règles de GEMINI.md et la conception de docs/conception.md.
Lis le fichier $context (description et diff de la PR #$Pr), puis les fichiers du dépôt si besoin.
Ne modifie AUCUN fichier.
Réponds en français, en Markdown, avec exactement ces sections :
## Bugs (ce qui va casser en jeu, avec fichier et ligne)
## API douteuses (méthodes Minecraft/Fabric/Cobblemon qui n'existent peut-être pas en 1.21.1 ; vérifie avec les MCP minecraft-modding et mcmodding)
## Conception (écarts avec docs/conception.md)
## Améliorations (facultatif, court)
Si une section est vide, écris « Rien. ». Ne flatte pas, sois précis.
"@

$geminiArgs = @("-p", $prompt)
if ($Model) { $geminiArgs += @("-m", $Model) }
$review = (agy @geminiArgs) -join "`n"

$body = "### Relecture Gemini`n`n$review`n`n_Relecture automatique par Gemini (Antigravity CLI). Claude y répond avant fusion._"
$body | gh pr comment $Pr --body-file -
Remove-Item $context -ErrorAction SilentlyContinue
Write-Host "Relecture de Gemini postée sur la PR #$Pr."

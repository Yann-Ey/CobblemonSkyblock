<#
.SYNOPSIS
  Fait coder une issue GitHub par Gemini (Antigravity CLI « agy »), puis ouvre la PR que Claude relira.

.DESCRIPTION
  Étapes :
    1. Crée une branche propre gemini/issue-<N> à partir de main.
    2. Donne à Gemini (agy) le texte de l'issue + les règles de GEMINI.md.
    3. Vérifie que Gemini a bien fait un commit.
    4. Pousse la branche et ouvre une PR « Closes #<N> ».
  Gemini utilise ton compte Google (abonnement) : aucune clé API n'est nécessaire.

.EXAMPLE
  .\tools\gemini-task.ps1 -Issue 42
  .\tools\gemini-task.ps1 -Issue 42 -Model <nom affiché par agy models>
#>
param(
    [Parameter(Mandatory = $true)][int]$Issue,
    [string]$Model = ""
)

$ErrorActionPreference = "Stop"

# Windows PowerShell 5.1 casse les accents par défaut : on force l'UTF-8 pour Gemini, git et gh.
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

# Vérifie que les trois outils nécessaires sont installés avant de toucher au dépôt.
foreach ($tool in @("git", "gh", "agy")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "Outil manquant : $tool. Voir docs/chaine-ia.md (Installation)."
    }
}

# On refuse de travailler sur un dépôt sale : Gemini mélangerait ses changements avec les tiens.
if (git status --porcelain) {
    throw "Le dépôt a des changements non commités. Commite ou range-les d'abord."
}

$branch = "gemini/issue-$Issue"
git fetch origin main
git switch -C $branch origin/main

# Récupère le titre et le texte de l'issue depuis GitHub.

# Sécurité : le dépôt est public. On ne donne jamais à Gemini (qui a tous les droits sur le PC)
# un texte écrit par quelqu'un d'autre que les comptes autorisés (injection de prompt).
$AllowedAuthors = @("Yann-Ey")
$data = gh issue view $Issue --json title,body,author,comments | ConvertFrom-Json
if ($AllowedAuthors -notcontains $data.author.login) { throw "Issue #$Issue écrite par $($data.author.login) : refusée (auteur non autorisé)." }
$foreign = @($data.comments | Where-Object { $AllowedAuthors -notcontains $_.author.login })
if ($foreign.Count -gt 0) { Write-Warning "Commentaires d'autres comptes ignorés : ils ne sont pas transmis à Gemini." }
$title = $data.title

$prompt = @"
Tu es le codeur du projet. Respecte strictement les règles de GEMINI.md.
Ta tâche est l'issue GitHub #$Issue.

Titre : $title

$($data.body)

Quand tu as fini : compile (.\gradlew.bat build), corrige les erreurs, puis fais UN commit
« feat: <résumé> (#$Issue) » avec ce qui a été fait, les choix faits et comment tester en jeu.
Ne pousse pas et n'ouvre pas de PR.
"@

$before = git rev-parse HEAD
# --dangerously-skip-permissions : Gemini travaille seul sur une branche jetable, tout est relu ensuite.
$geminiArgs = @("-p", $prompt, "--dangerously-skip-permissions")
if ($Model) { $geminiArgs += @("-m", $Model) }
agy @geminiArgs

# Si Gemini a modifié des fichiers sans commiter, on commite à sa place pour ne rien perdre.
if (git status --porcelain) {
    git add -A
    git commit -m "feat: $title (#$Issue)" -m "Commit de secours : Gemini n'a pas commité lui-même."
}
if ((git rev-parse HEAD) -eq $before) {
    throw "Gemini n'a rien produit. Rien n'est poussé."
}

git push -u origin $branch

$body = @"
Closes #$Issue

Code écrit par **Gemini (Antigravity CLI)**, à relire par **Claude** avant fusion.

$(git log -1 --format=%b)
"@
gh pr create --base main --head $branch --title "$title (#$Issue)" --body $body
Write-Host "PR ouverte. Dis à Claude : « relis la PR de l'issue #$Issue »."

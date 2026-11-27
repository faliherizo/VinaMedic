# EF-025 — Recherche d'un patient par la valeur exacte d'un identifiant, à l'écran

**Exigence.** EF-025 : retrouver un patient par la valeur exacte d'un identifiant typé (NAM, numéro de dossier), comparée par
empreinte ; la valeur ne doit jamais paraître dans une URL, un journal ni un cache (ADR 0006).
**Spécification** `e2e/tests/ef025-recherche-identifiant.spec.ts` · **données** `e2e/donnees/ef025-recherche-identifiant.json`.

```gherkin
# language: fr
Fonctionnalité: Recherche par identifiant dans l'écran de recherche des patients (UI-31)

  Contexte:
    Étant donné un patient fictif portant un NAM unique, créé dans le tenant de démonstration

  Scénario: Le patient se trouve par la valeur exacte de son NAM
    Lorsque l'utilisatrice choisit le type « Numéro d'assurance maladie », saisit la valeur exacte et lance la recherche par identifiant
    Alors le tableau « Résultats de la recherche par identifiant » ne présente que ce patient, avec le lien vers sa fiche
    Et l'adresse de la page ne contient pas la valeur saisie
    Et l'écran ne présente aucune violation d'accessibilité

  Scénario: Une valeur voisine ne trouve personne
    Lorsque l'utilisatrice saisit la même valeur dont le dernier caractère diffère
    Alors l'écran annonce « Aucun patient ne correspond à ces critères. »

  Scénario: Une recherche incomplète est expliquée sans interroger le serveur
    Lorsque l'utilisatrice lance la recherche par identifiant sans saisir de valeur
    Alors l'écran explique « Choisissez un type d'identifiant et saisissez sa valeur exacte. » sous le champ de la valeur
```

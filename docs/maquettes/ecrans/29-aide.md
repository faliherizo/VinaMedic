# 29 — Aide

| | |
|---|---|
| Exigences | EF-01 |
| Route | `/aide` (et bouton « Aide » du bandeau sur chaque écran) |
| Page React | `frontend/src/configuration/ui/page/PageAide.tsx (et PageAidesTenant.tsx)` |
| Permission (code) | session ouverte |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/29-aide-1280.svg) |
| Écarts | [E-01](../README.md#e-01) |

![Aide, portable](../svg/29-aide-1280.svg)

## But

Aide en ligne par écran, en français, complétée des consignes de l'organisation ; commandes clavier.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-01 | Toute l'interface est en français : libellés, boutons, aide, messages, exports | Aucune chaîne en dur ; catalogue `fr-CA` complet (essai de couverture i18n) ; aide en ligne par écran | aide en ligne par écran, en français (catalogue `aide.*`) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Tous les rôles : seuls les écrans permis sont listés ; compléments : `configuration.administrer`.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Chercher un écran ».
2. Aides des écrans : « Lire l'aide — <écran> ».
3. Commandes clavier.
4. Renvoi au guide d'utilisation.

## États

| État | Présentation |
|---|---|
| Vide | « Aucun écran ne correspond à votre recherche. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aide d'un écran : à quoi sert cet écran, étapes principales, notions, consignes de votre organisation. |

## Comportement responsive

390 px : une colonne. 1280 px : sections pleine largeur, texte limité à 80 caractères. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Liens d'aide nommés par l'écran ; la modale d'aide rend le focus au bouton « Aide ».
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

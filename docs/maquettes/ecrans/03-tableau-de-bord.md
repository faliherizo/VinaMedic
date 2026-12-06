# 03 — Tableau de bord

| | |
|---|---|
| Exigences | EF-11, EF-20 |
| Route | `/` |
| Page React | `frontend/src/commun/ui/page/PageTableauDeBord.tsx` |
| Permission (code) | session ouverte ; chaque indicateur filtré par sa permission |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/03-tableau-de-bord-1280.svg) |
| Écarts | [E-15](../README.md#e-15) |

![Tableau de bord, portable](../svg/03-tableau-de-bord-1280.svg)

## But

Donner en un coup d'œil l'état du programme : flux d'interface et, proposé, l'activité d'antibiogouvernance du jour.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-11 | Système d'alertes : liste, nouvelles du jour signalées, priorité (échelle), alertes impertinentes limitées, report à une date choisie | Priorité configurable ; « nouvelle » visible et annoncée (WCAG) ; suppression des doublons et délai de réarmement ; report remet l'alerte à la date | les nouvelles alertes du jour sont signalées dès l'accueil (proposé) |
| EF-20 | Gestion en temps réel d'un programme complet d'antibiogouvernance | Couverture des processus P1 à P6 | point d'entrée du programme en temps réel (P2, P3) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Tous les rôles ; un indicateur non permis n'est pas affiché (jamais un zéro). Composition choisie par l'administrateur à l'écran « Tableau de bord de l'organisation ».

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Indicateurs livrés : « Messages en exception » (À traiter), « Connecteurs actifs » (Flux surveillés).
2. Indicateurs proposés : nouvelles alertes aujourd'hui, interventions en attente de réponse, usagers que vous suivez.
3. Liens vers Alertes, Listes de travail, Interventions.

## États

| État | Présentation |
|---|---|
| Vide | Aucun indicateur permis : phrase d'explication. |
| Chargement | Chaque indicateur affiche « … » puis sa valeur ; « Non disponible » si sa source échoue. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : indicateurs empilés. 768 px : deux colonnes. 1280 px : trois colonnes. 1680 px : une rangée. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Indicateurs en liste (`ul`) ; la valeur suit son libellé dans l'ordre de lecture.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Indicateurs d'antibiogouvernance absents de l'écran livré (écart E-15).

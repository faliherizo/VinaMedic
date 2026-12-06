# 25 — Filtres combinés des alertes, des interventions et des listes de travail

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-04, EF-17 ; DV-2.3, DV-2.16 (story [VM-26](../../../docs/stories/VM-26.md)) | [`filtres-combines.json`](../resources/donnees/filtres-combines.json), [`listes-travail.json`](../resources/donnees/listes-travail.json) | `EtapesRequetes`, `EtapesListesTravail`, `EtapesInterventions`, `EtapesCommunes` |

**Ce que le client attend.** La pharmacienne restreint ses listes cliniques en combinant les filtres : plusieurs valeurs d'un même
filtre s'additionnent (OU), des filtres différents se cumulent (ET), un filtre vide ne restreint rien. Les alertes se filtrent par
état, priorité, règle et unité ; les interventions par type, résultat, période et unité ; les usagers d'une liste de travail par
médecin traitant, motif d'admission et spécialité. L'unité d'une alerte ou d'une intervention est celle où l'usager séjourne
aujourd'hui (ADR 0065). Une saisie illisible est refusée en nommant chaque champ fautif.

Les usagers sont ceux de `listes-travail.json` : Usager A, B et C en médecine à Hull, « Usager hors unité » en chirurgie à Gatineau.

```gherkin
# language: fr
Fonctionnalité: Filtres combinés des listes cliniques

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
    Et les usagers du jeu admis et en cours de séjour
```

## Alertes : état, priorité et unité combinés (EF-04)

```gherkin
  Scénario: EF-04 — Les alertes se filtrent par unité, priorités et états à la fois
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Et une alerte ouverte de rang 2 pour « Usager B »
    Et une alerte ouverte de rang 3 pour « Usager C »
    Et une alerte ouverte de rang 1 pour « Usager hors unité »
    Quand « lectrice alertes » effectue « les alertes urgentes ou élevées de la médecine de Hull » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »

  Scénario: EF-04 — Le filtre par unité retient l'usager qui y séjourne aujourd'hui
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Et une alerte ouverte de rang 1 pour « Usager hors unité »
    Quand « lectrice alertes » effectue « les alertes de la chirurgie de Gatineau » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »

  Scénario: EF-04 — Un autre organisme ne voit aucune alerte par l'unité d'un autre
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Quand « lectrice alertes » d'un autre tenant effectue « les alertes urgentes ou élevées de la médecine de Hull » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-04 — Une unité hors de la portée d'installation de la lectrice ne désigne aucun usager
    Étant donné une alerte ouverte de rang 1 pour « Usager hors unité »
    Quand « lectrice alertes » limitée à « installation HULL » effectue « les alertes de la chirurgie de Gatineau » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »
    Quand « lectrice alertes » limitée à « installation GATINEAU » effectue « les alertes de la chirurgie de Gatineau » du jeu « filtres-combines »
    Alors le champ « $.total » vaut « 1 »

  Scénario: EF-04 — Des filtres d'alertes illisibles sont refusés en nommant chaque champ
    Quand « lectrice alertes » effectue « les alertes aux filtres illisibles » du jeu « filtres-combines »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « etat » avec le code « decision.alerte.filtre.etat-invalide »
    Et l'erreur nomme le champ « unite » avec le code « decision.alerte.filtre.unite-invalide »
    Et l'erreur nomme le champ « priorite » avec le code « decision.alerte.filtre.priorite-invalide »

  Scénario: EF-04 — Les choix des filtres d'alertes sont réservés aux lecteurs des alertes
    Quand « lectrice alertes » effectue « les options des filtres d'alertes » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Quand « pharmacienne ligne du temps » effectue « les options des filtres d'alertes » du jeu « filtres-combines »
    Alors la réponse a le statut 403
```

## Interventions : type, résultat, période et unité combinés (EF-04)

```gherkin
  Scénario: EF-04 — Les interventions se filtrent par types, période et unité à la fois
    Étant donné les types et les résultats d'intervention désignés par l'organisme
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager A » du jeu « filtres-combines »
    Et « pharmacienne intervenante » a effectué « l'arrêt refusé de l'Usager B » du jeu « filtres-combines »
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager hors unité » du jeu « filtres-combines »
    Quand « pharmacienne intervenante » effectue « les désescalades et arrêts du jour en médecine à Hull » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Quand « pharmacienne intervenante » effectue « les interventions acceptées ou refusées en médecine à Hull » du jeu « filtres-combines »
    Alors le champ « $.total » vaut « 1 »
    Quand « pharmacienne intervenante » effectue « les interventions à venir » du jeu « filtres-combines »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-04 — Un autre organisme ne voit aucune intervention par l'unité d'un autre
    Étant donné les types et les résultats d'intervention désignés par l'organisme
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager A » du jeu « filtres-combines »
    Quand « pharmacienne intervenante » d'un autre tenant effectue « les désescalades et arrêts du jour en médecine à Hull » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-04 — Une période inversée est refusée sur sa date de fin
    Quand « pharmacienne intervenante » effectue « les interventions d'une période inversée » du jeu « filtres-combines »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « intervention.filtre.periode-inversee »

  Scénario: EF-04 — Une date et un type illisibles sont refusés en nommant chaque champ
    Quand « pharmacienne intervenante » effectue « les interventions d'une date illisible » du jeu « filtres-combines »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « du » avec le code « intervention.filtre.date-invalide »
    Et l'erreur nomme le champ « type » avec le code « intervention.filtre.type-invalide »

  Scénario: EF-04 — Les choix des filtres d'interventions sont réservés aux lecteurs des interventions
    Quand « pharmacienne intervenante » effectue « les options des filtres d'interventions » du jeu « filtres-combines »
    Alors la réponse a le statut 200
    Quand « lectrice alertes » effectue « les options des filtres d'interventions » du jeu « filtres-combines »
    Alors la réponse a le statut 403
```

## Listes de travail : médecin, motif et spécialité combinés (EF-17)

```gherkin
  Scénario: EF-17 — Les usagers d'une liste se filtrent par médecin et spécialité à la fois
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » filtrée par « médecin MD-11 en médecine » du jeu
    Alors la liste présente, dans l'ordre, « Usager A »

  Scénario: EF-17 — Plusieurs médecins et plusieurs motifs s'additionnent, puis se cumulent
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » filtrée par « MD-11 ou MD-12, pneumonie ou infection urinaire, par âge » du jeu
    Alors la liste présente, dans l'ordre, « Usager A, Usager B »

  Scénario: EF-17 — Un code de spécialité que l'ADT ne peut pas avoir transmis est refusé en nommant le paramètre
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » filtrée par « spécialité au code trop long » du jeu
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « specialite » avec le code « suivi.liste-travail.filtre.code-trop-long »

  Scénario: EF-17 — Les filtres proposent les valeurs portées par les usagers de la liste
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » lit les valeurs des filtres de la liste « unité »
    Alors la réponse a le statut 200
    Et le champ « $.medecins[*].code » compte 2 éléments
    Et le champ « $.medecins[0].code » vaut « MD-11 »
    Et le champ « $.motifs[*].code » compte 3 éléments
    Et le champ « $.specialites[*].code » compte 2 éléments

  Scénario: EF-17 — Les valeurs des filtres d'une liste restent réservées à son organisme et aux gestionnaires de listes
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « gestionnaire des rapports » lit les valeurs des filtres de la liste « unité »
    Alors la réponse a le statut 403
    Quand « pharmacienne d'unité » d'un autre tenant lit les valeurs des filtres de la liste « unité »
    Alors la réponse a le statut 404
```

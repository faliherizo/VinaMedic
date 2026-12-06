# 26 — Usager et lieu dans les alertes et les interventions ; alertes ouvertes de l'usager

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-11, EF-13, EF-17 ; DV-2.10, DV-2.12, DV-2.16 (story [VM-27](../../../docs/stories/VM-27.md)) | [`usager-lieu.json`](../resources/donnees/usager-lieu.json), [`filtres-combines.json`](../resources/donnees/filtres-combines.json), [`listes-travail.json`](../resources/donnees/listes-travail.json) | `EtapesRequetes`, `EtapesListesTravail`, `EtapesInterventions`, `EtapesCommunes` |

**Ce que le client attend.** La pharmacienne localise l'usager en alerte sans ouvrir son dossier : chaque alerte et chaque
intervention nomment l'installation et l'unité où l'usager séjourne aujourd'hui (dernier mouvement de son séjour en cours, reçu de
l'ADT). Un lieu situé dans une installation que la lectrice n'est pas autorisée à consulter n'est jamais rendu. La fiche de l'usager
présente ses seules alertes ouvertes (nouvelle, vue, reportée).

Les usagers sont ceux de `listes-travail.json` : Usager A, B et C en médecine à Hull, « Usager hors unité » en chirurgie à Gatineau.

```gherkin
# language: fr
Fonctionnalité: Usager et lieu dans les alertes, les interventions et la fiche de l'usager

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
    Et les usagers du jeu admis et en cours de séjour
```

## Alertes : installation et unité de l'usager (EF-17, EF-11)

```gherkin
  Scénario: EF-17 — Chaque alerte nomme l'installation et l'unité où séjourne son usager
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Et une alerte ouverte de rang 2 pour « Usager hors unité »
    Quand « lectrice alertes » effectue « toutes les alertes » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Et le champ « $.elements[0].lieu.installationCode » vaut « HULL »
    Et le champ « $.elements[0].lieu.uniteNom » vaut « Médecine »
    Et le champ « $.elements[1].lieu.installationCode » vaut « GATINEAU »
    Et le champ « $.elements[1].lieu.uniteNom » vaut « Chirurgie »

  Scénario: EF-17 — Le lieu d'un séjour hors de la portée d'installation de la lectrice n'est pas rendu
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Et une alerte ouverte de rang 2 pour « Usager hors unité »
    Quand « lectrice alertes » limitée à « installation HULL » effectue « toutes les alertes » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Et le champ « $.elements[0].lieu.uniteNom » vaut « Médecine »
    Et le champ « $.elements[1].lieu » vaut « null »
    Et le champ « $.elements[*].lieu.installationCode » compte 1 élément
    Quand « lectrice alertes » limitée à « installation GATINEAU » effectue « toutes les alertes » du jeu « usager-lieu »
    Alors le champ « $.elements[1].lieu.uniteNom » vaut « Chirurgie »
    Et le champ « $.elements[0].lieu » vaut « null »
    Et le champ « $.elements[*].lieu.installationCode » compte 1 élément

  Scénario: EF-11 — Une alerte lue seule porte le lieu de son usager ; celle d'un autre organisme est introuvable
    Étant donné une alerte ouverte de rang 2 pour « Usager A »
    Et « lectrice alertes » a effectué « retenir l'alerte de rang 2 de l'Usager A » du jeu « usager-lieu »
    Quand « lectrice alertes » effectue « l'alerte de rang 2 de l'Usager A » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.lieu.uniteNom » vaut « Médecine »
    Quand « lectrice alertes » d'un autre tenant effectue « l'alerte de rang 2 de l'Usager A » du jeu « usager-lieu »
    Alors la réponse a le statut 404
```

## Interventions : installation et unité de l'usager (EF-13, EF-17)

```gherkin
  Scénario: EF-13 — Chaque intervention nomme le lieu de son usager, jamais hors de la portée de la lectrice
    Étant donné les types et les résultats d'intervention désignés par l'organisme
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager A » du jeu « filtres-combines »
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager hors unité » du jeu « filtres-combines »
    Quand « pharmacienne intervenante » effectue « les interventions de l'Usager A » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].lieu.installationCode » vaut « HULL »
    Et le champ « $.elements[0].lieu.uniteNom » vaut « Médecine »
    Quand « pharmacienne intervenante » limitée à « installation HULL » effectue « les interventions de l'Usager hors unité » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].lieu » vaut « null »

  Scénario: EF-13 — Un autre organisme ne voit ni les interventions ni le lieu des usagers
    Étant donné les types et les résultats d'intervention désignés par l'organisme
    Et « pharmacienne intervenante » a effectué « la désescalade de l'Usager A » du jeu « filtres-combines »
    Quand « pharmacienne intervenante » d'un autre tenant effectue « toutes les interventions » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »
```

## Fiche de l'usager : ses alertes ouvertes (EF-17, EF-11)

```gherkin
  Scénario: EF-17 — La fiche de l'usager présente ses seules alertes ouvertes
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Et une alerte ouverte de rang 2 pour « Usager A »
    Et une alerte ouverte de rang 1 pour « Usager B »
    Et « pharmacienne dépistage » a effectué « retenir l'alerte de rang 2 de l'Usager A » du jeu « usager-lieu »
    Et « pharmacienne dépistage » a effectué « l'alerte de rang 2 de l'Usager A déclarée impertinente » du jeu « usager-lieu »
    Quand « lectrice alertes » effectue « les alertes ouvertes de l'Usager A » du jeu « usager-lieu »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].priorite.rang » vaut « 1 »
    Et le champ « $.elements[0].etat » vaut « NOUVELLE »

  Scénario: EF-17 — Les alertes de l'usager sont réservées aux lecteurs des alertes
    Étant donné une alerte ouverte de rang 1 pour « Usager A »
    Quand « pharmacienne ligne du temps » effectue « les alertes ouvertes de l'Usager A » du jeu « usager-lieu »
    Alors la réponse a le statut 403
```

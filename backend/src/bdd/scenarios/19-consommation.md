# 19 — Consommation des antimicrobiens : DDD, DOT, LOT ; antibiotiques avant et pendant l'infection

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-08 (DV-2.7), EF-26 (DV-2.25), EF-04 et EF-07 par médecin prescripteur — stories [VM-07](../../../docs/stories/VM-07.md), [VM-18](../../../docs/stories/VM-18.md), [ADR 0047](../../../docs/adr/0047-consommation-calculee-a-la-lecture.md) | [`consommation.json`](../resources/donnees/consommation.json) | `EtapesConsommation`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La consommation des antimicrobiens en DDD, DOT et LOT pour 1 000 jours-présence, par période,
unité, molécule, classe ATC et voie (EF-08) ; pour un usager, les antibiotiques reçus avant une infection et pendant son
traitement (EF-26). Une administration qui ne peut être valorisée est comptée à part et signalée, jamais ignorée ; une DDD révisée
ne s'applique qu'à partir de sa date d'effet.

**Préparation.** Tenant neuf par scénario ; le jeu de référence de la fiche (§ 9 : du 1er au 10 juillet 2026, unités A et B de
l'installation H1, 22 jours-présence, 17 administrations de cinq molécules) est chargé par son script, partagé avec
`JeuReferenceConsommationTest` ; chaque valeur attendue y a été calculée à la main.

```gherkin
# language: fr
Fonctionnalité: Consommation des antimicrobiens pour 1 000 jours-présence

  Contexte:
    Étant donné un tenant inscrit
    Et les séjours, les administrations et les DDD du jeu de référence de juillet 2026
```

## Indicateurs DDD, DOT, LOT (EF-08)

```gherkin
  Scénario: EF-08 — le total et chaque unité rendent DDD, DOT et LOT pour 1 000 jours-présence, au centième
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 par unité » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.joursPresence » vaut « 22 »
    Et le champ « $.total.dddPour1000 » vaut « 413.69 »
    Et le champ « $.total.dotPour1000 » vaut « 590.91 »
    Et le champ « $.total.lotPour1000 » vaut « 545.45 »
    Et le champ « $.lignes.elements[0].unite.code » vaut « A »
    Et le champ « $.lignes.elements[0].indicateurs.dddPour1000 » vaut « 410.05 »
    Et le champ « $.lignes.elements[1].unite.code » vaut « B »
    Et le champ « $.lignes.elements[1].indicateurs.lotPour1000 » vaut « 538.46 »

  Scénario: EF-08 — chaque molécule porte son abréviation locale et sa classe ATC
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 par molécule » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[*].molecule.code » vaut « ["AMOX","CEFTRI","FOSFO","PIP-TAZO","VANCO"] »
    Et le champ « $.lignes.elements[3].molecule.abreviation » vaut « P/T »
    Et le champ « $.lignes.elements[3].molecule.classeAtc » vaut « J01CR »
    Et le champ « $.lignes.elements[3].indicateurs.dddPour1000 » vaut « 51.95 »

  Scénario: EF-08 — une molécule se ventile par voie
    Quand « lectrice consommation » effectue « les indicateurs de l'amoxicilline de juillet 2026 par voie » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 2 éléments
    Et le champ « $.lignes.elements[0].voie » vaut « IV »
    Et le champ « $.lignes.elements[1].voie » vaut « PO »
    Et le champ « $.lignes.elements[1].indicateurs.dddPour1000 » vaut « 181.82 »

  Scénario: EF-08 — la classe ATC filtre par préfixe
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 de la classe J01D » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.total.dot » vaut « 2 »
    Et le champ « $.total.dddPour1000 » vaut « 90.91 »

  Scénario: EF-08 — le filtre d'unité signale à part la dose hors séjour
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 de l'unité A » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.joursPresence » vaut « 9 »
    Et le champ « $.nonCalculables[0].motif » vaut « HORS_SEJOUR_NON_ATTRIBUABLE »
    Et le champ « $.nonCalculables[0].molecules[0] » vaut « CEFTRI »

  Scénario: EF-08 — une administration non valorisable est comptée à part, son motif nommé
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.nonCalculables[*].motif » vaut « ["DDD_ABSENTE","UNITE_NON_CONVERTIBLE","SEJOUR_INCONNU"] »

  Scénario: EF-08 — une DDD révisée ne s'applique qu'à partir de sa date d'effet, unité par unité
    Quand « lectrice consommation » effectue « les indicateurs de l'amoxicilline orale de juillet 2026 par unité » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].unite.code » vaut « A »
    Et le champ « $.lignes.elements[0].indicateurs.ddd » vaut « 0.0 »
    Et le champ « $.lignes.elements[1].unite.code » vaut « B »
    Et le champ « $.lignes.elements[1].indicateurs.ddd » vaut « 4.0 »

  Scénario: EF-08 — la consommation d'un autre organisme est invisible
    Quand « lectrice consommation » d'un autre tenant effectue « les indicateurs de juillet 2026 par unité » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.joursPresence » vaut « 0 »
    Et le champ « $.total.administrations » vaut « 0 »

  Scénario: EF-08 — une période de plus d'un an est refusée sur sa borne de fin
    Quand « lectrice consommation » effectue « les indicateurs de plus d'un an » du jeu « consommation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « consommation.periode.trop-longue »

  Scénario: EF-08 — une période inversée est refusée
    Quand « lectrice consommation » effectue « les indicateurs d'une période inversée » du jeu « consommation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « consommation.periode.inversee »

  Scénario: EF-08 — la date de début est exigée
    Quand « lectrice consommation » effectue « les indicateurs sans date de début » du jeu « consommation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « du » avec le code « commun.validation.requis »

  Scénario: EF-08 — sans la permission de la consommation, les indicateurs sont refusés
    Quand « pharmacienne administrations » effectue « les indicateurs de juillet 2026 » du jeu « consommation »
    Alors la réponse a le statut 403
```

## Par médecin prescripteur (EF-04, EF-07 — VM-18)

Le jeu de référence porte le médecin transmis en ORC-12 : la pipéracilline-tazobactam est prescrite par « Tremblay, Anne »
(1234567), la vancomycine par 7654321 sans nom transmis ; les autres doses n'ont pas de prescripteur.

```gherkin
  Scénario: EF-07 — la consommation se ventile par médecin prescripteur, les doses sans prescripteur en tête
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 par médecin prescripteur » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 3 éléments
    Et le champ « $.lignes.elements[*].medecin.identifiant » vaut « ["1234567","7654321"] »
    Et le champ « $.lignes.elements[1].medecin.nom » vaut « Tremblay, Anne »
    Et le champ « $.total.dddPour1000 » vaut « 413.69 »

  Scénario: EF-04 — le filtre d'un médecin restreint la population à ses doses
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 du médecin 7654321 » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.total.dot » vaut « 2 »

  Scénario: EF-04 — un identifiant de médecin mal formé est refusé sur son champ
    Quand « lectrice consommation » effectue « les indicateurs de juillet 2026 d'un médecin mal formé » du jeu « consommation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « medecin » avec le code « consommation.filtre.medecin-invalide »
```

## Antibiotiques avant et pendant l'infection (EF-26)

```gherkin
  Scénario: EF-26 — les molécules reçues avant l'épisode et pendant son traitement, par fenêtre
    Quand « pharmacienne consommation » effectue « les antibiotiques de l'usager P2 avant et pendant l'infection du 6 juillet 2026 » du jeu « consommation »
    Alors la réponse a le statut 200
    Et le champ « $.avant.du » vaut « 2026-07-01 »
    Et le champ « $.avant.au » vaut « 2026-07-05 »
    Et le champ « $.avant.molecules[0].molecule.code » vaut « AMOX »
    Et le champ « $.avant.molecules[0].voies[0] » vaut « PO »
    Et le champ « $.pendant.du » vaut « 2026-07-06 »
    Et le champ « $.pendant.au » vaut « 2026-07-08 »
    Et le champ « $.pendant.lot » vaut « 3 »
    Et le champ « $.pendant.molecules[*].molecule.code » vaut « ["AMOX","FOSFO","PIP-TAZO"] »
    Et le champ « $.pendant.molecules[0].premierJour » vaut « 2026-07-06 »
    Et le champ « $.pendant.molecules[0].dernierJour » vaut « 2026-07-07 »

  Scénario: EF-26 — une fenêtre de plus d'un an est refusée sur son champ
    Quand « pharmacienne consommation » effectue « les antibiotiques de l'usager P2 sur une fenêtre de 400 jours » du jeu « consommation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « joursAvant » avec le code « consommation.fenetre.jours-invalides »

  Scénario: EF-26 — la lecture des indicateurs ne donne pas accès aux antibiotiques d'un usager
    Quand « lectrice consommation » effectue « les antibiotiques de l'usager P2 avant et pendant l'infection du 6 juillet 2026 » du jeu « consommation »
    Alors la réponse a le statut 403

  Scénario: EF-26 — l'usager d'un autre organisme est introuvable
    Quand « pharmacienne consommation » d'un autre tenant effectue « les antibiotiques de l'usager P2 avant et pendant l'infection du 6 juillet 2026 » du jeu « consommation »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « consommation.patient.introuvable »
```

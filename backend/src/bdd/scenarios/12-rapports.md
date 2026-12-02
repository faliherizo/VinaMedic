# 12 — Rapports préconfigurés et ad hoc, filtres combinés, exports PDF / Excel / CSV

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-04 (DV-2.3), EF-05 (DV-2.4), EF-06 (DV-2.5), EF-07 (DV-2.6) ; EF-03 — stories [VM-15](../../../docs/stories/VM-15.md) et [VM-15b](../../../docs/stories/VM-15b.md), [ADR 0055](../../../docs/adr/0055-rapports-composes-par-sources-publiees.md) ; EF-27 (DV-2.26) — stories [VM-16](../../../docs/stories/VM-16.md) et [VM-16b](../../../docs/stories/VM-16b.md), [ADR 0056](../../../docs/adr/0056-correlations-par-niveau-et-periode.md), [ADR 0059](../../../docs/adr/0059-evenements-sans-culture-et-correlation-decalee.md) | [`rapports.json`](../resources/donnees/rapports.json) | `EtapesRapports`, `EtapesEvenementsLaboratoire`, `EtapesCommunes` |

**Ce que le client attend.** L'équipe d'antibiogouvernance obtient en temps réel les rapports dont elle a besoin : consommation,
alertes du dépistage, interventions et leur suivi (total, acceptées, refusées, en attente), profils de résistance. Elle combine
des filtres à valeurs multiples, enregistre les rapports qu'elle reproduit souvent (un superutilisateur les administre) et les
exporte en PDF, Excel ou CSV.

**Préparation.** Tenant neuf par scénario ; catalogues des types et résultats d'intervention désignés ; cette semaine, trois
interventions consignées par l'API (deux désescalades dont une acceptée, un arrêt refusé) ; les alertes, émises par le moteur de
dépistage, sont posées directement à leur date.

```gherkin
# language: fr
Fonctionnalité: Rapports préconfigurés et ad hoc, filtres combinés, exports

  Contexte:
    Étant donné les catalogues d'intervention de l'organisme
```

## Catalogue et rapports en temps réel (EF-07, EF-05)

```gherkin
  Scénario: EF-07 — le catalogue propose les quatre rapports de l'antibiogouvernance
    Quand « pharmacienne ATB » consulte le catalogue des rapports
    Alors la réponse a le statut 200
    Et le champ « $ » compte 5 éléments
    Et le champ « $[0].type » vaut « CONSOMMATION »
    Et le champ « $[3].type » vaut « RESISTANCE »

  Scénario: EF-07 — le rapport des interventions compte chaque type par résultat, en attente compris
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Quand « pharmacienne ATB » produit le rapport « interventions de la semaine »
    Alors la réponse a le statut 200
    Et le rapport compte la ligne « Désescalade | Acceptée | 1 »
    Et le rapport compte la ligne « Désescalade | En attente de réponse | 1 »
    Et le rapport compte la ligne « Arrêt du traitement | Refusée | 1 »

  Scénario: EF-07 — le rapport des alertes totalise chaque règle par état
    Étant donné en juin 2026, deux alertes de la règle « DUREE » et une de la règle « DOSE »
    Quand « pharmacienne ATB » produit le rapport « alertes de juin 2026 »
    Alors la réponse a le statut 200
    Et le champ « $.lignes » compte 2 éléments
    Et le rapport compte la ligne « Durée de traitement | 2 | 0 | 0 | 0 | 0 | 2 »
```

## Filtres combinés à valeurs multiples (EF-04)

```gherkin
  Scénario: EF-04 — plusieurs valeurs d'un même filtre se cumulent
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Quand « pharmacienne ATB » produit le rapport « désescalades et arrêts de la semaine »
    Alors la réponse a le statut 200
    Et le champ « $.lignes » compte 3 éléments

  Scénario: EF-04 — un filtre restreint le rapport à ses valeurs
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Quand « pharmacienne ATB » produit le rapport « arrêts de la semaine »
    Alors la réponse a le statut 200
    Et le champ « $.lignes » compte 1 élément
    Et le rapport compte la ligne « Arrêt du traitement | Refusée | 1 »

  Scénario: EF-04 — le filtre d'une règle restreint le rapport des alertes
    Étant donné en juin 2026, deux alertes de la règle « DUREE » et une de la règle « DOSE »
    Quand « pharmacienne ATB » produit le rapport « alertes d'une règle filtrée »
    Alors la réponse a le statut 200
    Et le champ « $.lignes » compte 1 élément
    Et le rapport compte la ligne « Durée de traitement | 1 | 0 | 0 | 0 | 0 | 1 »

  Scénario: EF-04 — un filtre que le type de rapport n'admet pas est refusé en le nommant
    Quand « pharmacienne ATB » produit le rapport « interventions filtrées par règle »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « filtres »
    Et la réponse est refusée avec le code « rapport.filtre.inconnu »

  Scénario: EF-04 — une période de plus de 366 jours est refusée
    Quand « pharmacienne ATB » produit le rapport « période de deux ans »
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « rapport.periode.invalide »
```

## Valeurs proposées aux filtres (EF-04, VM-15b)

Les filtres se choisissent parmi les référentiels du tenant (types d'intervention, règles, lieux, molécules, organismes), libellés
dans chaque langue, plutôt que par saisie de codes.

```gherkin
  Scénario: EF-04 — le filtre des types d'intervention propose les types en vigueur, libellés
    Quand « pharmacienne ATB » consulte les valeurs proposées au filtre « types »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 2 éléments
    Et le champ « $[?(@.valeur == 'DESESCALADE')].libelles['fr-CA'] » vaut « ["Désescalade"] »
    Et la réponse ne contient pas « ANCIEN »

  Scénario: EF-04 — la superutilisatrice qui compose un rapport préconfiguré lit aussi les valeurs proposées
    Quand « superutilisatrice » consulte les valeurs proposées au filtre « types »
    Alors la réponse a le statut 200

  Scénario: EF-04 — un filtre qu'aucun rapport n'admet est refusé en nommant le filtre
    Quand « pharmacienne ATB » consulte les valeurs proposées au filtre « patients »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « filtre » avec le code « rapport.filtre.inconnu »

  Scénario: EF-04 — sans permission sur les rapports, aucune valeur n'est proposée (403)
    Quand « conseillère PCI » consulte les valeurs proposées au filtre « types »
    Alors la réponse a le statut 403
```

## Rapports préconfigurés (EF-05, EF-03)

```gherkin
  Scénario: EF-05 — la superutilisatrice enregistre un rapport que la pharmacienne exécute sur sa période glissante
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Et le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand « pharmacienne ATB » exécute le rapport préconfiguré
    Alors la réponse a le statut 200
    Et le champ « $.lignes » compte 3 éléments

  Scénario: EF-05 — seule la superutilisatrice administre les rapports préconfigurés
    Quand « pharmacienne ATB » enregistre le rapport préconfiguré du jeu
    Alors la réponse a le statut 403

  Scénario: EF-05 — la superutilisatrice revoit un rapport préconfiguré sur la version lue
    Étant donné le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand « superutilisatrice » revoit le rapport préconfiguré sur la version « 0 »
    Alors la réponse a le statut 204

  Scénario: EF-03 — une révision sur une version dépassée est refusée (409)
    Étant donné le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Et « superutilisatrice » revoit le rapport préconfiguré sur la version « 0 »
    Quand « superutilisatrice » revoit le rapport préconfiguré sur la version « 0 »
    Alors la réponse a le statut 409

  Scénario: EF-05 — le rapport préconfiguré d'un organisme reste introuvable pour un autre (404)
    Étant donné le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand un autre organisme exécute le rapport préconfiguré
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « rapport.modele.introuvable »
```

## Exports (EF-06) et droits

```gherkin
  Scénario: EF-06 — le rapport s'exporte en CSV pour Excel
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Quand « pharmacienne ATB » exporte le rapport « interventions de la semaine » en « csv »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « csv » de type « text/csv »
    Et le fichier exporté contient « Désescalade;Acceptée;1 »

  Scénario: EF-06 — le rapport s'exporte en classeur Excel
    Quand « pharmacienne ATB » exporte le rapport « interventions de la semaine » en « xlsx »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « xlsx » de type « spreadsheetml »

  Scénario: EF-06 — le rapport s'exporte en PDF
    Quand « pharmacienne ATB » exporte le rapport « interventions de la semaine » en « pdf »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « pdf » de type « application/pdf »

  Scénario: EF-06 — un format d'export inconnu est refusé
    Quand « pharmacienne ATB » exporte le rapport « interventions de la semaine » en « docx »
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « rapport.format.inconnu »

  Scénario: EF-06 — un rapport préconfiguré s'exporte par son identifiant, sa période résolue par le serveur (VM-15b)
    Étant donné cette semaine, deux désescalades dont une acceptée, et un arrêt refusé
    Et le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand « pharmacienne ATB » exporte le rapport préconfiguré en « csv »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « csv » de type « text/csv »
    Et le fichier exporté contient « Désescalade;Acceptée;1 »

  Scénario: EF-06 — le rapport préconfiguré d'un organisme ne s'exporte pas pour un autre (404)
    Étant donné le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand un autre organisme exporte le rapport préconfiguré en « pdf »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « rapport.modele.introuvable »

  Scénario: EF-06 — exporter un rapport préconfiguré demande la permission d'exécuter (403)
    Étant donné le rapport préconfiguré du jeu, enregistré par la superutilisatrice
    Quand « superutilisatrice » exporte le rapport préconfiguré en « csv »
    Alors la réponse a le statut 403

  Scénario: EF-05 — sans la permission d'exécuter, aucun rapport n'est produit (403)
    Quand « conseillère PCI » produit le rapport « interventions de la semaine »
    Alors la réponse a le statut 403
```

## Corrélations consommation ↔ résistance ↔ événements (EF-27)

Le calcul des points (niveau × période) et des coefficients est prouvé sur des ports simulés (`SourceCorrelationTest`) ; ces
scénarios prouvent le contrat de bout en bout : le type proposé, les quatre synthèses toujours rendues avec leur nombre de points
(immédiates, puis à décalage d'une période — VM-16b), les bornes, et les événements sans culture (toxines, VM-16b, ADR 0059) :
l'analyse d'événement désignée par l'organisme est proposée au filtre, et ses résultats positifs sont comptés une fois par usager.

```gherkin
  Scénario: EF-27 — les corrélations se demandent par niveau et période, avec un organisme événement choisi par l'organisme
    Quand « pharmacienne ATB » produit le rapport « corrélations du trimestre »
    Alors la réponse a le statut 200
    Et le champ « $.colonnes[0].code » vaut « niveau »
    Et le champ « $.syntheses[0].code » vaut « consommation-resistance »
    Et le champ « $.syntheses[1].code » vaut « consommation-evenements »
    Et le champ « $.syntheses[0].points » vaut « 0 »

  Scénario: EF-27 — les corrélations à décalage d'une période accompagnent les corrélations immédiates (VM-16b)
    Quand « pharmacienne ATB » produit le rapport « corrélations du trimestre »
    Alors la réponse a le statut 200
    Et le champ « $.syntheses[2].code » vaut « consommation-resistance-decalee »
    Et le champ « $.syntheses[3].code » vaut « consommation-evenements-decalee »
    Et le champ « $.syntheses[3].points » vaut « 0 »

  Scénario: EF-27 — une analyse d'événement désignée par l'organisme est proposée au filtre des événements (VM-16b)
    Étant donné l'organisme désigne « Toxine de C. difficile » comme analyse d'événement
    Quand « pharmacienne ATB » consulte les valeurs proposées au filtre « evenements »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 1 élément
    Et le champ « $[0].libelles['fr-CA'] » vaut « Toxine de C. difficile »

  Scénario: EF-27 — une toxine positive sans culture compte comme événement, une fois par usager sur la période (VM-16b)
    Étant donné l'organisme désigne « Toxine de C. difficile » comme analyse d'événement
    Et en novembre 2026, deux toxines positives sans culture pour un usager et une pour un autre
    Quand les corrélations comptent les événements de la toxine en novembre 2026
    Alors le laboratoire compte 2 événements

  Scénario: EF-27 — plus de douze périodes sont refusées sans troncature
    Quand « pharmacienne ATB » produit le rapport « corrélations sur treize mois »
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « rapport.volume-depasse »

  Scénario: EF-27 — un regroupement autre qu'un niveau et une période est refusé
    Quand « pharmacienne ATB » produit le rapport « corrélations par antimicrobien »
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « rapport.regroupement.inconnu »
```


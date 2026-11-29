# 09 — Interventions typées et leur suivi ; historique immuable

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-13 (DV-2.12) ; EF-03 (DV-2.2), EF-11 (DV-2.10), EF-34 — story [VM-12](../../../docs/stories/VM-12.md), [ADR 0052](../../../docs/adr/0052-interventions-historique-en-ajout-seul-alerte-traitee-par-port-publie.md) | [`interventions.json`](../resources/donnees/interventions.json) | `EtapesInterventions`, `EtapesCommunes` |

**Ce que le client attend.** Chaque intervention de la pharmacienne ATB est documentée : son **type** et son **résultat**
(acceptée, refusée, sans réponse) viennent des catalogues de l'organisme, jamais du code ; elle répond le plus souvent à une
alerte, qui passe alors à « traitée » ; son **suivi est daté** ; son **historique est immuable** — une erreur se corrige par une
entrée motivée, jamais en effaçant. Deux personnes qui écrivent en même temps : la seconde est avertie (409) au lieu d'écraser.

**Préparation.** Tenant neuf par scénario ; catalogues des types (`DESESCALADE`, `ARRET`) et des résultats (`ACCEPTEE`,
`REFUSEE`) désignés pour `intervention.types` et `intervention.resultats` ; un usager inscrit ; profils de la matrice des
opérations par rôle (`interventions.json`), plus un rôle composé par l'organisme qui consigne sans traiter les alertes
(« pharmacienne en formation »).

```gherkin
# language: fr
Fonctionnalité: Interventions typées et leur suivi ; historique immuable

  Contexte:
    Étant donné les types et les résultats d'intervention désignés par l'organisme
    Et un usager inscrit
```

## Intervention typée, en attente de réponse (EF-13)

```gherkin
  Scénario: EF-13 — une intervention typée se consigne et reste en attente de réponse
    Quand « pharmacienne ATB » consigne une intervention pour l'usager
    Alors la réponse a le statut 201
    Et l'intervention est de type « DESESCALADE » et en attente de réponse

  Scénario: EF-13 — un type absent du catalogue de l'organisme est refusé en nommant le champ
    Quand « pharmacienne ATB » consigne une intervention de type « INCONNU » pour l'usager
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « type »
```

## Réponse à une alerte (EF-13, EF-11, EF-03)

```gherkin
  Scénario: EF-11 — l'intervention en réponse à une alerte la fait passer à « traitée »
    Étant donné une alerte ouverte pour l'usager
    Quand « pharmacienne ATB » consigne une intervention en réponse à l'alerte, sur la version lue
    Alors la réponse a le statut 201
    Et l'alerte est « TRAITEE »

  Scénario: EF-03 — une alerte modifiée entre-temps est signalée et rien n'est écrit
    Étant donné une alerte ouverte pour l'usager
    Et « médecin infectiologue » marque l'alerte vue
    Quand « pharmacienne ATB » consigne une intervention en réponse à l'alerte, sur la version lue
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « commun.conflit.modification-concurrente »
    Et aucune intervention n'est consignée

  Scénario: EF-11 — sans la permission de traiter les alertes, répondre à une alerte est refusé et l'alerte reste ouverte (403)
    Étant donné une alerte ouverte pour l'usager
    Quand « pharmacienne en formation » consigne une intervention en réponse à l'alerte, sur la version lue
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « decision.alerte.traitement-interdit »
    Et l'alerte est « NOUVELLE »
    Et aucune intervention n'est consignée
```

## Suivi daté et historique immuable (EF-13)

```gherkin
  Scénario: EF-13 — un suivi daté pose le résultat obtenu
    Étant donné une intervention consignée pour l'usager
    Quand « médecin infectiologue » ajoute un suivi daté d'aujourd'hui avec le résultat « ACCEPTEE »
    Alors la réponse a le statut 204
    Et le résultat courant de l'intervention est « ACCEPTEE »
    Et l'historique compte 2 entrées

  Scénario: EF-13 — une correction est une entrée motivée qui laisse l'entrée corrigée lisible
    Étant donné une intervention consignée pour l'usager
    Quand « pharmacienne ATB » corrige le type de l'intervention avec le motif du jeu
    Alors la réponse a le statut 204
    Et l'intervention est de type « ARRET » et sa consignation garde le type « DESESCALADE »

  Scénario: EF-13 — une correction sans motif est refusée
    Étant donné une intervention consignée pour l'usager
    Quand « pharmacienne ATB » corrige le type de l'intervention sans motif
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « motif »

  Scénario: EF-03 — un second suivi préparé sur la même version est refusé (409)
    Étant donné une intervention consignée pour l'usager
    Et « médecin infectiologue » ajoute un suivi daté d'aujourd'hui avec le résultat « REFUSEE »
    Quand « pharmacienne ATB » ajoute un suivi daté d'aujourd'hui avec le résultat « ACCEPTEE »
    Alors la réponse a le statut 409
    Et l'historique compte 2 entrées
```

## Piste d'audit, isolation et droits (EF-34)

```gherkin
  Scénario: EF-34 — chaque entrée de l'historique est consignée au journal de preuve, sans texte clinique
    Quand « pharmacienne ATB » consigne une intervention pour l'usager
    Alors le journal de preuve consigne « INTERVENTION_CONSIGNEE » pour l'usager

  Scénario: Une intervention d'un autre tenant est introuvable (404)
    Étant donné une intervention consignée pour l'usager
    Quand « pharmacienne ATB » d'un autre tenant ouvre l'intervention
    Alors la réponse a le statut 404

  Scénario: Une conseillère en lecture seule ne consigne pas d'intervention (403)
    Quand « conseillère PCI » consigne une intervention pour l'usager
    Alors la réponse a le statut 403
```

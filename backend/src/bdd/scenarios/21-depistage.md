# 21 — Dépistage des opportunités d'intervention : règles versionnées, alertes priorisées, avertissements

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-10 (DV-2.9), EF-11 (DV-2.10), EF-23 (DV-2.22), EF-24 (DV-2.23), EF-29 (DV-2.28) ; EF-03 — story [VM-10](../../../docs/stories/VM-10.md), [ADR 0048](../../../docs/adr/0048-depistage-apres-validation-passage-quotidien-cle-usager-regle.md) | [`depistage.json`](../resources/donnees/depistage.json) | `EtapesDepistage`, `EtapesAntibioprophylaxie` (« le dépistage s'exécute »), `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le logiciel repère les situations qui demandent une intervention et suggère une optimisation
(EF-10), selon des paramètres faciles à configurer (EF-23), pour les seules molécules sous surveillance (EF-24) ; il avertit
d'une prescription hors des paramètres définis (EF-29). Les alertes se listent par priorité, les nouvelles du jour signalées ;
une alerte se lit, se reporte ou se déclare impertinente avec un motif (EF-11). Une règle n'entre en vigueur qu'approuvée par une
autre personne que son auteur.

**Préparation.** Tenant neuf par scénario ; l'échelle de priorité (URGENTE, FAIBLE), les molécules et leurs périodes de
surveillance, l'usager et ses administrations quotidiennes (1 g IV) sont posés en base comme les poseraient le référentiel et la
réception RAS ; les règles, l'approbation, le passage du dépistage et les alertes passent par l'API ou par la boîte du dépistage.

```gherkin
# language: fr
Fonctionnalité: Dépistage des opportunités d'intervention

  Contexte:
    Étant donné l'échelle de priorité de l'organisme et un usager hospitalisé
    Et la molécule « MERO » de classe ATC « J01DH02 », sous surveillance depuis 60 jours
```

## Règles paramétrées, versionnées, approuvées par une autre personne (EF-23)

```gherkin
  Scénario: EF-23 — une règle rédigée reste un brouillon tant qu'une autre personne ne l'a pas approuvée
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « la règle de durée » du jeu « depistage »
    Alors la réponse a le statut 200
    Et le champ « $.versions[0].statut » vaut « BROUILLON »

  Scénario: EF-23 — l'auteur d'un brouillon ne peut pas l'approuver, même muni de la permission d'approuver
    Étant donné « pharmacienne rédactrice et approbatrice » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Quand « pharmacienne rédactrice et approbatrice » effectue « l'approbation de la règle de durée » du jeu « depistage »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « decision.regle.approbation-par-l-auteur »

  Scénario: EF-23 — sans la permission d'approuver, l'approbation est refusée
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « l'approbation de la règle de durée » du jeu « depistage »
    Alors la réponse a le statut 403

  Scénario: EF-23 — un brouillon non approuvé ne dépiste rien
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-23 — un nouveau seuil approuvé s'applique dès sa date d'effet
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « pharmacienne dépistage » a effectué « la rédaction d'un seuil de durée de 5 jours » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation du seuil de 5 jours » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 6 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.elements[0].motif.code » vaut « decision.motif.duree-depassee »
    Et le champ « $.elements[0].versionRegle » vaut « 2 »

  Scénario: EF-23 — un seuil hors bornes est refusé en nommant le paramètre
    Quand « pharmacienne dépistage » effectue « la rédaction d'une règle au seuil hors bornes » du jeu « depistage »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « parametres.dureeMaxJours » avec le code « decision.parametre.hors-bornes »

  Scénario: EF-23 — une priorité absente de l'échelle de l'organisme est refusée
    Quand « pharmacienne dépistage » effectue « la rédaction d'une règle de priorité hors échelle » du jeu « depistage »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[*].champ » vaut « ["priorite"] »

  Scénario: EF-23 — sans la permission des règles, la rédaction est refusée
    Quand « lectrice alertes » effectue « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Alors la réponse a le statut 403
```

## Dépistage et motif de l'alerte (EF-10, EF-24, EF-29)

```gherkin
  Scénario: EF-10 — un traitement qui dépasse la durée de la règle émet une alerte motivée, avec la suggestion de la règle
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].nature » vaut « ALERTE »
    Et le champ « $.elements[0].motif.code » vaut « decision.motif.duree-depassee »
    Et le champ « $.elements[0].suggestion['fr-CA'] » vaut « Réévaluer le traitement »
    Et le champ « $.elements[0].priorite.code » vaut « URGENTE »

  Scénario: EF-10 — un traitement dans la durée de la règle n'émet aucune alerte
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 3 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-10 — un nouveau constat actualise l'alerte ouverte sans la dupliquer
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « MERO » administrée à l'usager chaque jour depuis 1 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.total » vaut « 1 »

  Scénario: EF-24 — une molécule retirée de la surveillance cesse d'alerter
    Étant donné la molécule « IMI » de classe ATC « J01DH51 », retirée de la surveillance aujourd'hui
    Et « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « IMI » administrée à l'usager chaque jour depuis 10 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-29 — une dose au-dessus du maximum de la règle émet un avertissement qui nomme le paramètre franchi
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de dose du méropénem » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de dose » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 1 jours
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « depistage »
    Alors le champ « $.elements[0].nature » vaut « AVERTISSEMENT »
    Et le champ « $.elements[0].motif.code » vaut « decision.motif.prescription-hors-parametres »
    Et le champ « $.elements[0].motif.arguments.parametre » vaut « doseMax »
```

## Liste des alertes et actions (EF-11, EF-03)

```gherkin
  Scénario: EF-11 — une alerte émise aujourd'hui est signalée parmi les nouvelles du jour
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Quand « lectrice alertes » effectue « les nouvelles alertes du jour » du jeu « depistage »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].estNouvelleDuJour » vaut « true »
    Et le champ « $.elements[0].etat » vaut « NOUVELLE »

  Scénario: EF-11 — une alerte lue sur sa version passe à « vue »
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « la lecture de l'alerte sur sa version » du jeu « depistage »
    Alors la réponse a le statut 204
    Et « lectrice alertes » effectue « l'alerte » du jeu « depistage »
    Et le champ « $.etat » vaut « VUE »

  Scénario: EF-11 — une alerte se reporte à une date choisie
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « le report de l'alerte de trois jours » du jeu « depistage »
    Alors la réponse a le statut 204
    Et « lectrice alertes » effectue « l'alerte » du jeu « depistage »
    Et le champ « $.etat » vaut « REPORTEE »

  Scénario: EF-11 — un report à aujourd'hui est refusé sur sa date
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « le report de l'alerte à aujourd'hui » du jeu « depistage »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « jusquAu » avec le code « decision.alerte.report-invalide »

  Scénario: EF-11 — une alerte impertinente est close avec son motif, et ne se traite plus
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Et « pharmacienne dépistage » a effectué « l'alerte déclarée impertinente avec son motif » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « la lecture de l'alerte close » du jeu « depistage »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « decision.alerte.etat-incompatible »

  Scénario: EF-03 — agir sur une alerte exige la version lue
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « pharmacienne dépistage » effectue « la lecture de l'alerte sans version lue » du jeu « depistage »
    Alors la réponse a le statut 428
    Et le champ « $.code » vaut « commun.conflit.version-requise »

  Scénario: EF-11 — la lecture des alertes ne donne pas le droit de les traiter
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « lectrice alertes » effectue « la lecture de l'alerte sur sa version » du jeu « depistage »
    Alors la réponse a le statut 403

  Scénario: EF-11 — un état de filtre inconnu est nommé
    Quand « lectrice alertes » effectue « les alertes d'un état inconnu » du jeu « depistage »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « etat »

  Scénario: EF-11 — l'alerte d'un autre organisme est introuvable
    Étant donné « pharmacienne dépistage » a effectué « la rédaction de la règle de durée des carbapénèmes » du jeu « depistage »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de durée » du jeu « depistage »
    Et « MERO » administrée à l'usager chaque jour depuis 10 jours
    Et le dépistage s'exécute
    Et « lectrice alertes » a effectué « les alertes de l'usager » du jeu « depistage »
    Quand « lectrice alertes » d'un autre tenant effectue « l'alerte » du jeu « depistage »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « decision.alerte.introuvable »
```

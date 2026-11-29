# 11 — Antibioprophylaxie chirurgicale : choix, moment, durée jugés par règles

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-28 (DV-2.27) ; EF-10, EF-23 (règles versionnées, approuvées par une autre personne) ; EF-03 (verrou optimiste) | [`prophylaxie.json`](../resources/donnees/prophylaxie.json) | `EtapesAntibioprophylaxie`, `EtapesCommunes` |

**Ce que le client attend.** La solution facilite la surveillance qualitative de l'antibioprophylaxie lors des interventions
chirurgicales, telle que le MSSS la requiert : le **choix** de l'antibiotique, le **moment** de son administration (avant
l'incision) et sa **durée** (au plus 24 h) sont jugés par des **règles configurables** du tenant, qui alertent dans le flux des
alertes ; un taux de conformité par règle mesure une période. Aucune interface du Bordereau ne transmettant l'heure d'incision, le
cas chirurgical est saisi par le pharmacien ([VM-11 §1](../../../docs/stories/VM-11.md)). La conformité juge chaque chirurgie par
la version de règle en vigueur **le jour de son incision** (aucune rétroactivité, ADR 0048) : une règle approuvée aujourd'hui ne
juge que les chirurgies d'aujourd'hui.

**Préparation.** Chaque scénario part d'un tenant neuf : échelle de priorité et types de chirurgie désignés, deux molécules sous
surveillance, un usager. Les règles sont rédigées par la pharmacienne et approuvées par l'approbatrice (quatre yeux, ADR 0048) ;
la boîte d'envoi du dépistage est consommée par l'étape « le dépistage s'exécute ».

```gherkin
# language: fr
Fonctionnalité: Antibioprophylaxie chirurgicale jugée par règles configurables

  Contexte:
    Étant donné un tenant inscrit
    Et l'antibioprophylaxie préparée pour le tenant
```

## Moment de l'antibioprophylaxie (EF-28 : avant l'incision)

```gherkin
  Scénario: Une chirurgie d'avant-hier sans dose avant sa fin émet l'alerte « antibioprophylaxie absente »
    Étant donné la règle « MOMENT » du jeu approuvée par une autre personne
    Quand « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et le dépistage s'exécute
    Alors une alerte de motif « decision.motif.prophylaxie-absente » est ouverte pour l'usager

  Scénario: Une dose administrée 30 minutes avant l'incision n'émet aucune alerte
    Étant donné la règle « MOMENT » du jeu approuvée par une autre personne
    Et « CEFAZ » administrée à l'usager 30 minutes avant l'incision
    Quand « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et le dépistage s'exécute
    Alors aucune alerte n'est ouverte pour l'usager

  Scénario: Une première dose deux heures avant l'incision est précoce
    Étant donné la règle « MOMENT » du jeu approuvée par une autre personne
    Et « CEFAZ » administrée à l'usager 120 minutes avant l'incision
    Quand « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et le dépistage s'exécute
    Alors une alerte de motif « decision.motif.prophylaxie-precoce » est ouverte pour l'usager
```

## Choix de l'antibiotique (EF-28)

```gherkin
  Scénario: Une dose d'induction d'une molécule non recommandée émet l'alerte de choix
    Étant donné la règle « CHOIX » du jeu approuvée par une autre personne
    Et « VANCO » administrée à l'usager 30 minutes avant l'incision
    Quand « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et le dépistage s'exécute
    Alors une alerte de motif « decision.motif.prophylaxie-choix » est ouverte pour l'usager
```

## Durée de l'antibioprophylaxie (EF-28 : au plus 24 h)

```gherkin
  Scénario: Une dose administrée 30 heures après la fin de la chirurgie émet l'alerte de prophylaxie prolongée
    Étant donné la règle « DUREE » du jeu approuvée par une autre personne
    Et « CEFAZ » administrée à l'usager 30 minutes avant l'incision
    Et « CEFAZ » administrée à l'usager 30 heures après la fin de la chirurgie
    Quand « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et le dépistage s'exécute
    Alors une alerte de motif « decision.motif.prophylaxie-prolongee » est ouverte pour l'usager
```

## Surveillance qualitative : conformité d'une période (EF-28, DV-2.27)

```gherkin
  Scénario: La conformité de la période juge la chirurgie par la règle en vigueur le jour de son incision
    Étant donné la règle « CHOIX » du jeu approuvée par une autre personne
    Et « VANCO » administrée à l'usager 30 minutes avant l'incision d'aujourd'hui
    Et « pharmacienne prophylaxie » saisit une chirurgie de l'usager incisée aujourd'hui
    Quand « lectrice prophylaxie » consulte la conformité des 7 derniers jours
    Alors la réponse a le statut 200
    Et la règle « CHOIX » compte 1 chirurgie non conforme sur 1 jugée

  Scénario: Une chirurgie terminée aujourd'hui sans dose reçue n'est pas encore jugée « absente »
    Étant donné la règle « MOMENT » du jeu approuvée par une autre personne
    Quand « pharmacienne prophylaxie » saisit une chirurgie de l'usager incisée aujourd'hui
    Et le dépistage s'exécute
    Alors aucune alerte n'est ouverte pour l'usager
```

## Règles configurables et saisie validée (EF-23, EF-28)

```gherkin
  Scénario: Une règle de prophylaxie sans son seuil est refusée en nommant le paramètre
    Quand « pharmacienne prophylaxie » rédige la règle « MOMENT-INCOMPLETE » du jeu
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « parametres.minutesAvantMax »

  Scénario: Une chirurgie qui finit avant son incision est refusée en nommant le champ
    Quand « pharmacienne prophylaxie » saisit une chirurgie de l'usager qui finit avant son incision
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « finLe »
```

## Refus : permission, autre tenant, concurrence (EF-28 ; EF-03)

```gherkin
  Scénario: Saisir une chirurgie sans la permission de saisie est refusé
    Quand « lectrice prophylaxie » saisit la chirurgie de l'usager
    Alors la réponse a le statut 403

  Scénario: Le cas chirurgical d'un tenant est introuvable depuis un autre tenant
    Étant donné « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Quand « pharmacienne prophylaxie » d'un autre tenant consulte le cas chirurgical
    Alors la réponse a le statut 404

  Scénario: Une annulation préparée sur une version dépassée est refusée
    Étant donné « pharmacienne prophylaxie » saisit la chirurgie de l'usager
    Et « pharmacienne prophylaxie » annule le cas chirurgical sur la version « 0 »
    Quand « pharmacienne prophylaxie » annule le cas chirurgical sur la version « 0 »
    Alors la réponse a le statut 409
```

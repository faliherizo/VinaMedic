# 09 — Listes de travail, annotation et transfert du suivi

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-09, EF-17, EF-03 ; DV-2.8, DV-2.16, DV-2.2 (story [VM-09](../../../docs/stories/VM-09.md)) | [`listes-travail.json`](../resources/donnees/listes-travail.json) | `EtapesListesTravail`, `EtapesCommunes` |

**Ce que le client attend.** Le pharmacien d'unité voit sa liste de travail : les usagers en cours de séjour dans son unité (ou une
clinique ambulatoire, ou une spécialité médicale), plus ceux qu'il y ajoute, moins ceux qu'il en retire ; il les annote. Il localise
l'usager en alerte et son parcours (lieu, durée, service, motif) depuis l'ADT, trie la liste par âge, sexe, spécialité, motif ou
durée, l'exporte vers Excel et transfère le suivi d'un usager à un collègue ; le transfert est journalisé.

Les usagers sont fictifs (`listes-travail.json`), admis dans les unités du tenant de référence ; « Usager hors unité » est en
chirurgie à Gatineau.

```gherkin
# language: fr
Fonctionnalité: Listes de travail, annotation et transfert du suivi

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
    Et les usagers du jeu admis et en cours de séjour
```

## La liste de l'unité, ses ajouts, ses retraits, ses annotations (EF-09 ; DV-2.8)

```gherkin
  Scénario: Le pharmacien d'unité voit les usagers en cours de séjour dans son unité, en alerte d'abord (EF-09, S2)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Et une alerte ouverte de rang 1 pour « Usager B »
    Quand « pharmacienne d'unité » consulte la liste « unité »
    Alors la liste compte 3 usagers, « Usager B » en premier

  Scénario: Il ajoute un usager d'une autre unité, en retire un autre et annote l'ajout (EF-09)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » retire « Usager C » de la liste « unité »
    Et « pharmacienne d'unité » ajoute « Usager hors unité » à la liste « unité » avec l'annotation « réévaluation » du jeu
    Et « pharmacienne d'unité » consulte la liste « unité » triée par « AGE »
    Alors la liste présente, dans l'ordre, « Usager A, Usager hors unité, Usager B »
    Et l'annotation « réévaluation » du jeu accompagne « Usager hors unité »

  Scénario: Une liste de spécialité réunit les usagers en cours de cette spécialité (EF-09)
    Étant donné « pharmacienne d'unité » crée la liste « spécialité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « spécialité » triée par « AGE »
    Alors la liste présente, dans l'ordre, « Usager A, Usager B »

  Scénario: Une liste personnelle ne contient que les usagers ajoutés (EF-09)
    Étant donné « pharmacienne d'unité » crée la liste « personnelle » du jeu
    Quand « pharmacienne d'unité » ajoute « Usager C » à la liste « personnelle » avec l'annotation « réévaluation » du jeu
    Et « pharmacienne d'unité » consulte la liste « personnelle »
    Alors la liste présente, dans l'ordre, « Usager C »

  Scénario: Une annotation préparée sur une version dépassée est refusée en nommant son auteur (EF-03)
    Étant donné « pharmacienne d'unité » crée la liste « personnelle » du jeu
    Et « pharmacienne d'unité » ajoute « Usager C » à la liste « personnelle » avec l'annotation « réévaluation » du jeu
    Et « collègue de garde » annote « Usager C » de la liste « personnelle » sur sa première version avec l'annotation « concurrente » du jeu
    Quand « pharmacienne d'unité » annote « Usager C » de la liste « personnelle » sur sa première version avec l'annotation « réévaluation » du jeu
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « commun.conflit.modification-concurrente »
```

## Usager en alerte, parcours, tri et export (EF-17 ; DV-2.16)

```gherkin
  Scénario: L'usager en alerte est localisé avec son parcours depuis l'ADT (EF-17)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Et une alerte ouverte de rang 2 pour « Usager A »
    Quand « pharmacienne d'unité » consulte la liste « unité » en alerte seulement
    Alors la liste présente, dans l'ordre, « Usager A »
    Et « Usager A » est en alerte de priorité de rang 2, avec sa localisation, sa durée, son service et son motif

  Plan du Scénario: La liste se trie par caractéristique de l'usager (EF-17)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » triée par « <tri> »
    Alors le premier usager est celui que le jeu attend pour le tri « <tri> »

    Exemples:
      | tri        |
      | AGE        |
      | DUREE      |
      | SEXE       |
      | SPECIALITE |
      | MOTIF      |

  Scénario: La liste ne garde que les usagers du motif d'admission reçu de l'ADT (EF-17, VM-19)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » du motif « PNEU »
    Alors la liste présente, dans l'ordre, « Usager A »

  Scénario: Un motif d'admission que l'ADT ne peut pas avoir transmis est refusé en nommant le paramètre (EF-17, VM-19)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » consulte la liste « unité » du motif « MOTIF-BEAUCOUP-TROP-LONG »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « suivi.liste-travail.motif-trop-long »

  Scénario: La liste s'exporte vers Excel (EF-17)
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » exporte la liste « unité » vers Excel
    Alors le fichier reçu est un classeur Excel nommé d'après la liste
```

## Transfert du suivi entre utilisateurs, journalisé (EF-17 ; DV-2.16)

```gherkin
  Scénario: Le suivi pris en charge puis transféré à un collègue est journalisé à chaque changement (EF-17)
    Quand « pharmacienne d'unité » prend en charge le suivi de « Usager A »
    Et « pharmacienne d'unité » transfère le suivi de « Usager A » à « collègue de garde » sur la version 0
    Alors le suivi de « Usager A » est confié à « collègue de garde »
    Et le journal chaîné consigne 2 changements de responsable du suivi de « Usager A »

  Scénario: Le suivi ne se transfère pas à une personne qui ne gère pas les listes de travail (EF-17)
    Quand « pharmacienne d'unité » prend en charge le suivi de « Usager A »
    Et « pharmacienne d'unité » transfère le suivi de « Usager A » à « gestionnaire des rapports » sur la version 0
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « suivi.suivi.destinataire-non-habilite »
    Et le journal chaîné consigne 1 changement de responsable du suivi de « Usager A »

  Scénario: Un transfert préparé sur une version dépassée est refusé (EF-03)
    Quand « pharmacienne d'unité » prend en charge le suivi de « Usager A »
    Et « pharmacienne d'unité » transfère le suivi de « Usager A » à « collègue de garde » sur la version 0
    Et « pharmacienne d'unité » transfère le suivi de « Usager A » à « pharmacienne d'unité » sur la version 0
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « commun.conflit.modification-concurrente »
```

## Refus (DV-4.4 ; isolation des tenants)

```gherkin
  Scénario: Sans la permission de gérer les listes, la liste est refusée
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « gestionnaire des rapports » consulte la liste « unité »
    Alors la réponse a le statut 403

  Scénario: Sans la permission de transférer, le suivi ne se prend pas en charge
    Quand « collègue de garde » prend en charge le suivi de « Usager A »
    Alors la réponse a le statut 403

  Scénario: Hors de sa portée d'installation, un usager n'est pas montré dans la liste (MT-07)
    Étant donné « pharmacienne d'unité » crée la liste « personnelle » du jeu
    Et « pharmacienne d'unité » ajoute « Usager A » à la liste « personnelle » avec l'annotation « réévaluation » du jeu
    Et « pharmacienne d'unité » ajoute « Usager hors unité » à la liste « personnelle » avec l'annotation « réévaluation » du jeu
    Quand « pharmacienne d'unité » limitée à « installation HULL » consulte la liste « personnelle »
    Alors la liste présente, dans l'ordre, « Usager A »

  Scénario: Hors de sa portée d'installation, le suivi d'un usager ne se prend pas en charge (MT-07)
    Quand « pharmacienne d'unité » limitée à « installation HULL » prend en charge le suivi de « Usager hors unité »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « suivi.patient-introuvable »

  Scénario: La liste d'un tenant est introuvable depuis un autre tenant
    Étant donné « pharmacienne d'unité » crée la liste « unité » du jeu
    Quand « pharmacienne d'unité » d'un autre tenant consulte la liste « unité »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « suivi.liste-travail-introuvable »
```

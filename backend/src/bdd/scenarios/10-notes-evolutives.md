# 10 — Notes évolutives par modèles, PDF/A, codes à barres, signature électronique

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-14 (DV-2.13), EF-15 (DV-2.14), EF-16 (DV-2.15) ; EF-03, EF-34 — stories [VM-13](../../../docs/stories/VM-13.md), [VM-13b](../../../docs/stories/VM-13b.md), [VM-13c](../../../docs/stories/VM-13c.md) et [VM-13d](../../../docs/stories/VM-13d.md), [ADR 0054](../../../docs/adr/0054-notes-evolutives-scellees-pdfa.md), [ADR 0061](../../../docs/adr/0061-signature-par-certificat-de-l-etablissement.md) | [`notes.json`](../resources/donnees/notes.json) | `EtapesNotes`, `EtapesCommunes` |

**Ce que le client attend.** La pharmacienne ATB rédige ses notes évolutives à partir de **modèles préétablis** que son
organisme configure (suggestions d'antibiogouvernance comprises), les **modifie**, puis les **signe** : la signature lie son
identité (mot de passe ressaisi), le contenu, l'heure et la version, et **toute modification ultérieure** se voit. La note
s'**imprime en PDF** avec le contenu minimal du dossier (numéros et **codes à barres** normalisés) ; imprimer divulgue le NAM et le
numéro de dossier : c'est consigné au journal de preuve.

**Préparation.** Tenant neuf par scénario ; catalogues des types et résultats d'intervention, et des types de document
(`NOTE-ATB`) désignés ; un usager et une intervention consignée ; la pharmacienne a un compte local (mot de passe du jeu) et
travaille depuis le réseau de l'organisme.

```gherkin
# language: fr
Fonctionnalité: Notes évolutives par modèles, PDF/A, codes à barres, signature électronique

  Contexte:
    Étant donné une intervention consignée pour un usager, avec les types de document désignés par l'organisme
    Et « pharmacienne ATB » a un compte local et travaille depuis le réseau de l'organisme
```

## Modèles préétablis (EF-14)

```gherkin
  Scénario: EF-14 — l'organisme crée un modèle préétabli portant ses suggestions
    Quand « pharmacienne ATB » crée le modèle de note du jeu
    Alors la réponse a le statut 201
    Et le modèle « REVISION-ATB » est listé

  Scénario: EF-14 — les types de document de l'organisme sont proposés à la saisie d'un modèle, retirés compris (VM-13b)
    Quand « pharmacienne ATB » consulte les types de document proposés aux modèles
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « NOTE-ATB »
    Et le champ « $[0].estEnVigueur » vaut « true »
    Et le champ « $[1].code » vaut « ANCIEN »
    Et le champ « $[1].estEnVigueur » vaut « false »

  Scénario: EF-14 — sans lecture des interventions ni administration des modèles, aucun type de document n'est proposé (403)
    Quand « signataire sans lecture » consulte les types de document proposés aux modèles
    Alors la réponse a le statut 403

  Scénario: EF-14 — un modèle qui cite une variable inconnue est refusé en nommant le champ
    Quand « pharmacienne ATB » crée un modèle de note dont le corps cite une variable inconnue
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « corps »

  Scénario: EF-14 — aucune note ne se génère d'un modèle désactivé
    Étant donné le modèle de note du jeu, désactivé
    Quand « pharmacienne ATB » génère une note du modèle pour l'intervention
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « intervention.modele.inactif »
```

## Note générée, modifiée, versions (EF-14, EF-03)

```gherkin
  Scénario: EF-14 — la note générée reprend les données de l'intervention et les suggestions du modèle
    Étant donné le modèle de note du jeu
    Quand « pharmacienne ATB » génère une note du modèle pour l'intervention
    Alors la réponse a le statut 201
    Et la note contient la recommandation de l'intervention et la suggestion du modèle

  Scénario: EF-14 — chaque modification ajoute une version ; aucune n'est écrasée
    Étant donné une note générée du modèle
    Quand « pharmacienne ATB » modifie la note sur la version lue
    Alors la réponse a le statut 204
    Et la note compte 2 versions et est « BROUILLON »

  Scénario: EF-03 — une modification sur une version dépassée est refusée (409)
    Étant donné une note générée du modèle
    Et « pharmacienne ATB » modifie la note sur la version lue
    Quand « pharmacienne ATB » modifie la note sur la version initiale
    Alors la réponse a le statut 409
```

## Signature électronique (EF-15)

```gherkin
  Scénario: EF-15 — la signature après ressaisie du mot de passe scelle la version ; la vérification nomme le signataire
    Étant donné une note générée du modèle
    Quand « pharmacienne ATB » signe la note avec son mot de passe
    Alors la réponse a le statut 204
    Et la vérification de la note est « INTACTE », signée à la version 1
    Et le journal de preuve consigne « NOTE_SIGNEE » pour la note

  Scénario: EF-15 — un mot de passe faux ne signe rien (403)
    Étant donné une note générée du modèle
    Quand « pharmacienne ATB » signe la note avec un mot de passe faux
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « intervention.note.signature-refusee »
    Et la vérification de la note est « NON_SIGNEE »

  Scénario: EF-15 — modifier après signature ramène la note au brouillon ; la signature reste attachée à sa version
    Étant donné une note générée du modèle, signée
    Quand « pharmacienne ATB » modifie la note sur la version lue
    Alors la réponse a le statut 204
    Et la note compte 2 versions et est « BROUILLON »
    Et la vérification de la note est « INTACTE », signée à la version 1

  Scénario: EF-15 — une altération du contenu signé faite hors de VinaMedic est détectée
    Étant donné une note générée du modèle, signée
    Et le contenu signé est modifié directement en base
    Quand « conseillère PCI » vérifie la note
    Alors la réponse a le statut 200
    Et la vérification de la note est « ALTEREE »
```

## Impression PDF/A, contenu minimal, accès (EF-16, EF-34)

```gherkin
  Scénario: EF-16 — la note s'imprime en PDF ; la divulgation est consignée au journal de preuve
    Étant donné une note générée du modèle, signée
    Quand « pharmacienne ATB » télécharge le PDF de la note
    Alors la réponse a le statut 200
    Et le document est un PDF
    Et le journal de preuve consigne « NOTE_IMPRIMEE » pour la note

  Scénario: EF-16 — sans la permission d'imprimer, aucun PDF n'est produit ni consigné (403)
    Étant donné une note générée du modèle
    Quand « conseillère PCI » télécharge le PDF de la note
    Alors la réponse a le statut 403
    Et le journal de preuve ne consigne pas « NOTE_IMPRIMEE »

  Scénario: Une note d'un autre tenant est introuvable (404)
    Étant donné une note générée du modèle
    Quand « pharmacienne ATB » d'un autre tenant ouvre la note
    Alors la réponse a le statut 404
```

## Dépôt au dossier de l'usager (EF-14, DV-2.13 ; VM-13c, ADR 0060)

L'organisme choisit comment ses notes signées rejoignent le dossier de l'usager : envoi HL7 MDM à son moteur d'interface (prouvé
contre un moteur simulé par `DepotsNotesControllerTest`), ou récupération par son système de dossier, qui accuse réception. Une note
n'est déposée qu'une fois signée ; chaque remise du document est une divulgation consignée.

```gherkin
  Scénario: EF-14 — une note signée est proposée au système du dossier de l'usager, qui la récupère et en accuse réception
    Étant donné l'organisme dépose ses notes signées par « RECUPERATION »
    Et une note générée du modèle, signée
    Quand « système du dossier de l'usager » consulte les dépôts en attente
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].version » vaut « 1 »
    Et le champ « $.elements[0].strategie » vaut « RECUPERATION »

  Scénario: EF-14 — la remise du document au dossier est consignée au journal de preuve ; l'accusé dépose la note une seule fois
    Étant donné l'organisme dépose ses notes signées par « RECUPERATION »
    Et une note générée du modèle, signée
    Et « système du dossier de l'usager » consulte les dépôts en attente
    Quand « système du dossier de l'usager » récupère le document du dépôt
    Alors la réponse a le statut 200
    Et le document est un PDF
    Et le journal de preuve consigne « NOTE_DEPOSEE » pour la note
    Et « système du dossier de l'usager » accuse la récupération du dépôt
    Et la réponse a le statut 204
    Et « système du dossier de l'usager » accuse la récupération du dépôt
    Et la réponse a le statut 409
    Et le champ « $.code » vaut « intervention.depot.non-recuperable »

  Scénario: EF-14 — sans stratégie de dépôt, une note signée n'est pas déposée automatiquement
    Étant donné une note générée du modèle, signée
    Quand « système du dossier de l'usager » consulte les dépôts en attente
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-14 — le dépôt HL7 exige l'hôte et le port du moteur d'interface, refus nommé sur son champ
    Quand « pilote des interfaces » choisit la stratégie de dépôt « HL7_MDM »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « destinationDepot »

  Scénario: EF-14 — la stratégie de dépôt relève de l'administration des interfaces, pas de la rédaction (403)
    Quand « pharmacienne ATB » choisit la stratégie de dépôt « RECUPERATION »
    Alors la réponse a le statut 403
```

## Qui scelle la signature (EF-15, DV-2.14 ; VM-13d, ADR 0061)

Par défaut, la plateforme scelle les notes signées (Ed25519). L'organisme peut faire sceller ses notes par le **certificat de son
établissement**, remis au coffre de l'éditeur : le PDF porte alors une signature PAdES vérifiable par tout lecteur PDF (prouvé avec un
certificat généré par `SignatureCachetsControllerTest`). Sans certificat déclaré, ce choix est refusé plutôt que de faire
échouer chaque signature ensuite.

```gherkin
  Scénario: EF-15 — sans certificat de l'établissement, le cachet de l'établissement est refusé et la plateforme scelle
    Quand « pharmacienne ATB » choisit la stratégie de signature « ETABLISSEMENT »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « intervention.note.certificat-invalide »
    Étant donné une note générée du modèle, signée
    Alors la signature de la note est scellée par « Ed25519 »

  Scénario: EF-15 — une stratégie de signature inconnue est refusée sur son champ
    Quand « pharmacienne ATB » choisit la stratégie de signature « CARTE_A_PUCE »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « strategieSignature »

  Scénario: EF-15 — le choix de la stratégie de signature relève de l'administration des notes (403)
    Quand « conseillère PCI » choisit la stratégie de signature « PLATEFORME »
    Alors la réponse a le statut 403
```

## Cachet VinaSign (EF-15, DV-2.14 ; VM-13e, ADR 0062)

L'organisme peut aussi faire cacheter ses notes par **VinaSign**, la plateforme de signature de Vina IT Solution : seule l'empreinte de
la note part, VinaSign rend un cachet horodaté que VinaMedic vérifie hors ligne, et le PDF porte une signature PAdES (prouvé contre une
doublure de VinaSign par `SignatureCachetsControllerTest` et `VinaSignTest`). Sans application VinaSign déclarée pour l'organisme, ce
choix est refusé.

```gherkin
  Scénario: EF-15 — sans application VinaSign déclarée, le cachet VinaSign est refusé et la plateforme scelle
    Quand « pharmacienne ATB » choisit la stratégie de signature « VINASIGN »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « intervention.signature.vinasign-non-configure »
    Étant donné une note générée du modèle, signée
    Alors la signature de la note est scellée par « Ed25519 »
```

# 13 — Référentiel des antimicrobiens : molécules, DDD datées, sélection « sous surveillance »

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-02 (DV-2.1), EF-19 (DV-2.18), EF-24 (DV-2.23) — story [VM-01](../../../docs/stories/VM-01.md), [ADR 0041](../../../docs/adr/0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md) | [`antimicrobiens.json`](../resources/donnees/antimicrobiens.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** L'organisme tient lui-même son référentiel des antimicrobiens : molécule, abréviation locale affichée
partout sans redéploiement (EF-02), DDD de référence par voie dont chaque révision est datée et n'efface pas l'ancienne (EF-19),
sélection des molécules « sous surveillance » à une date, chaque période conservée (EF-24). Aucune molécule, voie ni unité n'est
codée dans le logiciel.

**Préparation.** Tenant neuf par scénario ; l'administratrice de la pharmacie ajoute la molécule et, pour les DDD, crée et désigne
les catalogues de voies et d'unités. Les dates d'effet sont relatives au jour d'exécution (une date d'effet passée est refusée).

```gherkin
# language: fr
Fonctionnalité: Référentiel des antimicrobiens tenu par l'organisme

  Contexte:
    Étant donné un tenant inscrit
```

## Molécules et abréviation locale (EF-02)

```gherkin
  Scénario: EF-02 — une molécule ajoutée porte la classe ATC déduite de son code
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la liste des antimicrobiens » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].code » vaut « PIP-TAZO »
    Et le champ « $.elements[0].classeAtc » vaut « J01CR »

  Scénario: EF-02 — la nouvelle abréviation est servie dès sa saisie, sans redéploiement
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la nouvelle abréviation de PIP-TAZO sur la version lue » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et le champ « $.abreviation » vaut « P/T »
    Et le champ « $.code » vaut « PIP-TAZO »

  Scénario: EF-02 — un libellé français est exigé, le champ fautif nommé
    Quand « administratrice pharmacie » effectue « l'ajout d'un antimicrobien sans libellé français » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « libelles » avec le code « pharmacie.libelles.francais-requis »

  Scénario: EF-02 — un code ATC qui n'est pas de niveau 5 est refusé
    Quand « administratrice pharmacie » effectue « l'ajout d'un antimicrobien au code ATC incomplet » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « codeAtc » avec le code « pharmacie.antimicrobien.atc-invalide »

  Scénario: EF-02 — un code déjà employé dans l'organisme est refusé
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « pharmacie.antimicrobien.code-deja-utilise »

  Scénario: EF-02 — une lectrice ne modifie pas le référentiel
    Quand « lectrice pharmacie » effectue « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Alors la réponse a le statut 403

  Scénario: EF-02 — sans permission de la pharmacie, le référentiel n'est pas lisible
    Quand « gestionnaire » effectue « la liste des antimicrobiens » du jeu « antimicrobiens »
    Alors la réponse a le statut 403

  Scénario: EF-02 — la molécule d'un autre organisme est introuvable
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » d'un autre tenant effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « pharmacie.antimicrobien.introuvable »
```

## DDD de référence datées (EF-19)

```gherkin
  Scénario: EF-19 — une révision future de la DDD n'efface pas la DDD en vigueur
    Étant donné « administratrice pharmacie » a effectué « les catalogues de voies et d'unités désignés » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la DDD IV de 14 g dès aujourd'hui » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la DDD IV révisée à 12,5 g dans un an » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la liste des antimicrobiens » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].historiqueDdd » compte 2 éléments
    Et le champ « $.elements[0].dddEnVigueur » compte 1 élément
    Et le champ « $.elements[0].dddEnVigueur[0].quantite » vaut « 14 »

  Scénario: EF-19 — deux DDD de la même voie à la même date sont refusées
    Étant donné « administratrice pharmacie » a effectué « les catalogues de voies et d'unités désignés » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la DDD IV de 14 g dès aujourd'hui » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « la DDD IV de 16 g dès aujourd'hui » du jeu « antimicrobiens »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « pharmacie.ddd.deja-definie »

  Scénario: EF-19 — une DDD ne s'antidate pas
    Étant donné « administratrice pharmacie » a effectué « les catalogues de voies et d'unités désignés » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « la DDD IV de 14 g d'hier » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « effetDu » avec le code « pharmacie.date-effet.passee »

  Scénario: EF-19 — sans catalogues désignés, la voie d'une DDD ne peut être validée
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « la DDD IV de 14 g dès aujourd'hui » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « voie » avec le code « pharmacie.parametres.incomplets »
```

## Molécules sous surveillance (EF-24)

```gherkin
  Scénario: EF-24 — une molécule placée sous surveillance aujourd'hui l'est dès aujourd'hui
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la mise sous surveillance dès aujourd'hui » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la liste des antimicrobiens » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].estSousSurveillance » vaut « true »

  Scénario: EF-24 — le retrait clôt la période, qui reste conservée
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la mise sous surveillance dès aujourd'hui » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « le retrait de la surveillance dans 5 jours » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la liste des antimicrobiens » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].surveillances » compte 1 élément
    Et le champ « $.elements[0].estSousSurveillance » vaut « true »

  Scénario: EF-24 — une nouvelle période ne chevauche pas la précédente
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la mise sous surveillance dès aujourd'hui » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « le retrait de la surveillance dans 5 jours » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « la mise sous surveillance dans 3 jours » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « effetDu » avec le code « pharmacie.surveillance.chevauchement »

  Scénario: EF-24 — une molécule ne se retire pas le jour même de sa mise sous surveillance
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Et « administratrice pharmacie » a effectué « la mise sous surveillance dès aujourd'hui » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « le retrait de la surveillance aujourd'hui » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « effetDu » avec le code « pharmacie.surveillance.fin-avant-debut »

  Scénario: EF-24 — une lectrice ne change pas la sélection
    Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
    Quand « lectrice pharmacie » effectue « la mise sous surveillance dès aujourd'hui » du jeu « antimicrobiens »
    Alors la réponse a le statut 403
```

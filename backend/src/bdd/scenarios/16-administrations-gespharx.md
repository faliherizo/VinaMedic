# 16 — Administrations d'antibiotiques reçues de GespharX, au jour près

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-21 (DV-2.20), EF-22 (DV-2.21), EF-25 (DV-2.24) — stories [VM-04](../../../docs/stories/VM-04.md), [VM-04b](../../../docs/stories/VM-04b.md), [ADR 0042](../../../docs/adr/0042-administrations-hl7-correspondances-et-quarantaine-rejouable.md) | [`administrations.json`](../resources/donnees/administrations.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Les administrations d'antibiotiques arrivent de GespharX par HL7 (EF-21, EF-22) et donnent la
consommation de chaque usager au jour près : molécule, quantité, fréquence, voie (EF-25). Aucun code de GespharX n'est dans le
logiciel : le code médicament, la voie et l'unité se traduisent par les correspondances datées du tenant. Un message
intraitable est mis en quarantaine à motif nommé, puis rejoué après correction ; une administration reçue n'est jamais modifiée
ni effacée.

**Préparation.** Tenant neuf par scénario ; l'administratrice des interfaces configure, par l'API : installation, connecteur
GESPHARX-HULL, usager (NAM), antimicrobien PIP-TAZO, catalogues des voies, unités et médicaments, correspondances GESPHARX et
désignation `pharmacie.medicament`. Le moteur d'interface dépose ensuite les messages RAS^O17 sur le connecteur.

```gherkin
# language: fr
Fonctionnalité: Administrations d'antibiotiques reçues de GespharX

  Contexte:
    Étant donné un tenant inscrit
    Et « administratrice interfaces » a effectué « la configuration de GespharX » du jeu « administrations »
```

## Réception HL7 et consommation au jour près (EF-21, EF-25)

```gherkin
  Scénario: EF-25 — une dose reçue de GespharX est consignée au jour près, traduite par les correspondances du tenant
    Étant donné « moteur d'interface » a effectué « la dose GX-000123 » du jeu « administrations »
    Quand « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].antimicrobienCode » vaut « PIP-TAZO »
    Et le champ « $.elements[0].quantite » vaut « 4.5 »
    Et le champ « $.elements[0].unite » vaut « G »
    Et le champ « $.elements[0].voie » vaut « IV »
    Et le champ « $.elements[0].jour » vaut « 2026-11-27 »
    Et le champ « $.elements[0].frequence » vaut « Q8H »
    Et le champ « $.elements[0].etat » vaut « EN_VIGUEUR »

  Scénario: EF-21 — le moteur d'interface reçoit l'accusé du message traité
    Quand « moteur d'interface » effectue « la dose GX-000123 » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « TRAITE »

  Scénario: EF-21 — un message renvoyé (même MSH-10) est acquitté sans seconde administration
    Étant donné « moteur d'interface » a effectué « la dose GX-000123 » du jeu « administrations »
    Quand « moteur d'interface » effectue « la dose GX-000123 » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.doublon » vaut « true »
    Et « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Et le champ « $.total » vaut « 1 »

  Scénario: EF-21 — une ordonnance de GespharX est acceptée sans alimenter la consommation
    Quand « moteur d'interface » effectue « l'ordonnance GX-000132 » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « SANS_EFFET »

  Scénario: EF-25 — une annulation s'ajoute à l'administration sans l'effacer
    Étant donné « moteur d'interface » a effectué « la dose GX-000123 » du jeu « administrations »
    Et « moteur d'interface » a effectué « l'annulation GX-000130 de la dose » du jeu « administrations »
    Quand « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].etat » vaut « ANNULEE »

  Scénario: EF-25 — les administrations se lisent sur une période, bornes comprises
    Étant donné « moteur d'interface » a effectué « la dose GX-000123 » du jeu « administrations »
    Quand « pharmacienne administrations » effectue « les administrations de l'usager du 27 novembre 2026 » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément

  Scénario: EF-25 — un jour hors de la période n'est pas rendu
    Étant donné « moteur d'interface » a effectué « la dose GX-000123 » du jeu « administrations »
    Quand « pharmacienne administrations » effectue « les administrations de l'usager à partir du 28 novembre 2026 » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-25 — une période inversée est refusée sur sa borne de fin
    Quand « pharmacienne administrations » effectue « les administrations de l'usager sur une période inversée » du jeu « administrations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « pharmacie.administration.periode-invalide »

  Scénario: EF-25 — sans la permission des administrations, la lecture est refusée
    Quand « lectrice pharmacie » effectue « les administrations de l'usager » du jeu « administrations »
    Alors la réponse a le statut 403

  Scénario: EF-25 — l'usager d'un autre organisme est introuvable
    Quand « pharmacienne administrations » d'un autre tenant effectue « les administrations de l'usager » du jeu « administrations »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « pharmacie.patient.introuvable »
```

## Correspondances, quarantaine et rejeu (EF-22, EF-21)

```gherkin
  Scénario: EF-22 — un code GespharX sans correspondance met le message en quarantaine, sans rien consigner
    Quand « moteur d'interface » effectue « la dose GX-000125 d'un code sans correspondance » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « EXCEPTION »
    Et le champ « $.motif » vaut « pharmacie.administration.medicament-sans-correspondance »
    Et « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-22 — après l'ajout de la correspondance, le message en quarantaine se rejoue
    Étant donné « moteur d'interface » a effectué « la dose GX-000125 d'un code sans correspondance » du jeu « administrations »
    Et « administratrice interfaces » a effectué « la correspondance du code GX-NOUVEAU » du jeu « administrations »
    Et « administratrice interfaces » a effectué « la liste des exceptions » du jeu « administrations »
    Quand « administratrice interfaces » effectue « le rejeu du message en exception » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « TRAITE »
    Et « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Et le champ « $.total » vaut « 1 »

  Scénario: EF-22 — un rejeu encore refusé laisse le message en quarantaine
    Étant donné « moteur d'interface » a effectué « la dose GX-000125 d'un code sans correspondance » du jeu « administrations »
    Et « administratrice interfaces » a effectué « la liste des exceptions » du jeu « administrations »
    Quand « administratrice interfaces » effectue « le rejeu du message en exception » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « EXCEPTION »

  Scénario: EF-22 — seul l'administrateur des interfaces rejoue un message
    Étant donné « moteur d'interface » a effectué « la dose GX-000125 d'un code sans correspondance » du jeu « administrations »
    Et « administratrice interfaces » a effectué « la liste des exceptions » du jeu « administrations »
    Quand « pharmacienne administrations » effectue « le rejeu du message en exception » du jeu « administrations »
    Alors la réponse a le statut 403

  Scénario: EF-21 — un usager inconnu met le message en quarantaine sans l'inscrire
    Quand « moteur d'interface » effectue « la dose GX-000131 d'un usager inconnu » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « EXCEPTION »
    Et le champ « $.motif » vaut « integration.patient.non-rapproche »

  Scénario: EF-21 — un message auquel manque un segment obligatoire est mis en exception, non rejouable
    Quand « moteur d'interface » effectue « la dose GX-000150 sans segment de voie » du jeu « administrations »
    Alors la réponse a le statut 200
    Et le champ « $.motif » vaut « integration.message.segment-obligatoire-absent »
    Et « administratrice interfaces » effectue « la liste des exceptions » du jeu « administrations »
    Et le champ « $.elements[0].estRejouable » vaut « false »
```

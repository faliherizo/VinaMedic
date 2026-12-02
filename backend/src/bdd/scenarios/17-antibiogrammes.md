# 17 — Antibiogrammes reçus de Softmic, rattachés au résultat, en versions

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-22 (DV-2.21), EF-18 (DV-2.17) — story [VM-05](../../../docs/stories/VM-05.md), [ADR 0043](../../../docs/adr/0043-antibiogrammes-module-microbiologie-versions-en-ajout-seul.md) | [`antibiogrammes.json`](../resources/donnees/antibiogrammes.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Les antibiogrammes arrivent de Softmic par HL7 (EF-22) : par isolat, l'organisme et la sensibilité
S/I/R de chaque antibiotique, rattachés au résultat de laboratoire ; ils alimentent l'antibiogramme cumulé (EF-18,
fonctionnalité 18). Aucun code Softmic n'est dans le logiciel ; un message préliminaire, puis final, puis corrigé donne des
versions qui restent toutes consultables.

**Préparation.** Tenant neuf par scénario ; l'opératrice de la plateforme active la microbiologie du tenant (inactive par
défaut) ; l'administratrice du laboratoire configure, par l'API : installation, connecteur SOFTMIC-HULL, catalogues des
spécimens, organismes et antibiotiques, leurs correspondances SIL-P et la désignation `microbiologie.antibiotiques`. Les messages
ORU^R01 sont ceux de référence des essais d'intégration (`src/test/resources/hl7/softmic`).

```gherkin
# language: fr
Fonctionnalité: Antibiogrammes reçus de Softmic

  Contexte:
    Étant donné un tenant inscrit
    Et « opératrice de la plateforme » a effectué « l'activation de la microbiologie du tenant » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la configuration de Softmic » du jeu « antibiogrammes »
```

## Réception et lecture (EF-22)

```gherkin
  Scénario: EF-22 — une culture préliminaire donne un antibiogramme par isolat, traduit par les correspondances du tenant
    Étant donné « moteur d'interface » a effectué « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la recherche de l'usager H-123 » du jeu « antibiogrammes »
    Quand « microbiologiste antibiogrammes » effectue « les antibiogrammes de l'usager » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].versions[0].statut » vaut « PRELIMINAIRE »
    Et le champ « $.elements[0].versions[0].organisme.code » vaut « SARM »
    Et le champ « $.elements[0].versions[0].sensibilites » compte 3 éléments
    Et le champ « $.elements[0].versions[0].sensibilites[0].antimicrobien.abreviation » vaut « P/T »
    Et le champ « $.elements[0].versions[0].sensibilites[2].interpretation » vaut « R »

  Scénario: EF-22 — le résultat final s'ajoute en seconde version, la préliminaire reste intacte
    Étant donné « moteur d'interface » a effectué « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Et « moteur d'interface » a effectué « la culture finale » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la recherche de l'usager H-123 » du jeu « antibiogrammes »
    Quand « microbiologiste antibiogrammes » effectue « les antibiogrammes de l'usager » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.elements[?(@.numeroIsolat == '1')].versions[0].statut » vaut « ["PRELIMINAIRE"] »
    Et le champ « $.elements[?(@.numeroIsolat == '1')].versions[0].sensibilites[1].interpretation » vaut « ["S"] »
    Et le champ « $.elements[?(@.numeroIsolat == '1')].versions[1].statut » vaut « ["FINAL"] »
    Et le champ « $.elements[?(@.numeroIsolat == '1')].versions[1].sensibilites[1].interpretation » vaut « ["I"] »

  Scénario: EF-22 — une correction ajoute une troisième version sans rien effacer
    Étant donné « moteur d'interface » a effectué « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Et « moteur d'interface » a effectué « la culture finale » du jeu « antibiogrammes »
    Et « moteur d'interface » a effectué « la correction » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la recherche de l'usager H-123 » du jeu « antibiogrammes »
    Quand « microbiologiste antibiogrammes » effectue « les antibiogrammes de l'usager » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.elements[?(@.numeroIsolat == '1')].versions[*].statut » vaut « ["PRELIMINAIRE","FINAL","CORRIGE"] »

  Scénario: EF-22 — un message renvoyé est acquitté sans nouvelle version
    Étant donné « moteur d'interface » a effectué « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Quand « moteur d'interface » effectue « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.doublon » vaut « true »
    Et « administratrice laboratoire » effectue « la recherche de l'usager H-123 » du jeu « antibiogrammes »
    Et « microbiologiste antibiogrammes » effectue « les antibiogrammes de l'usager » du jeu « antibiogrammes »
    Et le champ « $.elements[0].versions » compte 1 élément

  Scénario: EF-22 — sans la permission de la microbiologie, les antibiogrammes ne se lisent pas
    Étant donné « moteur d'interface » a effectué « la culture préliminaire SFT-0001 » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la recherche de l'usager H-123 » du jeu « antibiogrammes »
    Quand « microbiologiste » effectue « les antibiogrammes de l'usager » du jeu « antibiogrammes »
    Alors la réponse a le statut 403
```

## Correspondances, quarantaine et rejeu (EF-22)

```gherkin
  Scénario: EF-22 — un antibiotique sans correspondance met tout le message en quarantaine
    Quand « moteur d'interface » effectue « le message d'un antibiotique sans correspondance » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « EXCEPTION »
    Et le champ « $.motif » vaut « microbiologie.correspondance.antibiotique-absente »

  Scénario: EF-22 — après l'ajout de la correspondance, le même message renvoyé est appliqué
    Étant donné « moteur d'interface » a effectué « le message d'un antibiotique sans correspondance » du jeu « antibiogrammes »
    Et « administratrice laboratoire » a effectué « la correspondance du code XYZ vers VANCO » du jeu « antibiogrammes »
    Quand « moteur d'interface » effectue « le message d'un antibiotique sans correspondance » du jeu « antibiogrammes »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « TRAITE »
    Et le champ « $.doublon » vaut « false »
```

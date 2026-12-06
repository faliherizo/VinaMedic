# 24 — Programme complet d'antibiogouvernance, de bout en bout (P1 à P6)

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-20 (DV-2.19) ; EF-19, EF-22, EF-23, EF-24, EF-13, EF-14, EF-15, EF-05 — story [VM-24](../../../docs/stories/VM-24.md) | [`programme.json`](../resources/donnees/programme.json), [`administrations.json`](../resources/donnees/administrations.json), [`notes.json`](../resources/donnees/notes.json), [`rapports.json`](../resources/donnees/rapports.json) | `EtapesRequetes`, `EtapesAntibioprophylaxie` (passage du dépistage), `EtapesInterventions`, `EtapesNotes`, `EtapesRapports`, `EtapesCommunes` |

**Ce que le client attend.** La solution gère **en temps réel un programme complet** d'antibiogouvernance (DV-2.19) : les six
processus du [périmètre](../../../docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/02_perimetre_acteurs_processus.md) §3
s'enchaînent sur un même usager, sans saisie de contournement ni donnée posée en base hors de leurs propres interfaces.

| Processus | Ce que le scénario fait | Résultat attendu |
|---|---|---|
| P6 Configuration | échelle de priorité, molécule sous surveillance, règle versionnée rédigée puis approuvée par une autre personne | règle en vigueur aujourd'hui |
| P1 Intégration | message HL7 RAS^O17 de GespharX daté du jour, traduit par les correspondances du tenant | administration consignée au jour |
| P2 Dépistage | l'administration inscrit l'usager au dépistage ; le passage évalue les règles en vigueur | alerte priorisée, version de règle portée |
| P3 Intervention | intervention en réponse à l'alerte, sur la version lue ; suivi « acceptée » | alerte traitée, intervention documentée |
| P4 Note | note générée du modèle, signée par mot de passe, déposée au dossier | note intègre, PDF récupéré par le dossier de l'usager |
| P5 Rapport | rapport des interventions de la semaine | l'intervention y est comptée |

Seuls les catalogues d'intervention, les types de document et le compte local de la signataire sont préparés en base, comme dans
les scénarios 09 et 10 : leur configuration par l'API est prouvée par ces scénarios.

```gherkin
# language: fr
Fonctionnalité: Programme complet d'antibiogouvernance

  Contexte:
    Étant donné un tenant inscrit
    Et « administratrice interfaces » a effectué « la configuration de GespharX » du jeu « administrations »
    Et les types et les résultats d'intervention désignés par l'organisme
    Et les types de document désignés par l'organisme
```

## P6 à P5 sur un même usager (EF-20 ; DV-2.19)

```gherkin
  Scénario: EF-20 — d'une règle approuvée au rapport, les six processus s'enchaînent sur un même usager
    # P6 — configuration de la terminologie et des règles
    Étant donné « administratrice interfaces » a effectué « l'échelle de priorité de l'organisme » du jeu « programme »
    Et « administratrice pharmacie » a effectué « la relecture de PIP-TAZO » du jeu « programme »
    Et « administratrice pharmacie » a effectué « la mise sous surveillance de PIP-TAZO dès aujourd'hui » du jeu « programme »
    Et « pharmacienne dépistage » a effectué « la rédaction de la règle de surveillance de PIP-TAZO » du jeu « programme »
    Et « approbatrice prophylaxie » a effectué « l'approbation de la règle de surveillance » du jeu « programme »
    # P1 — intégration d'un message clinique
    Quand « moteur d'interface » effectue « la dose GX-000901 du jour » du jeu « programme »
    Alors la réponse a le statut 200
    Et le champ « $.statut » vaut « TRAITE »
    Et « pharmacienne administrations » effectue « les administrations de l'usager » du jeu « administrations »
    Et le champ « $.elements[0].antimicrobienCode » vaut « PIP-TAZO »
    # P2 — dépistage et alerte
    Quand le dépistage s'exécute
    Et « lectrice alertes » effectue « les alertes de l'usager » du jeu « programme »
    Alors le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].motif.code » vaut « decision.motif.molecule-surveillee »
    Et le champ « $.elements[0].versionRegle » vaut « 1 »
    # P3 — revue d'alerte et intervention
    Quand « pharmacienne intervenante » effectue « l'intervention de désescalade en réponse à l'alerte » du jeu « programme »
    Alors la réponse a le statut 201
    Et « pharmacienne ATB » ajoute un suivi daté d'aujourd'hui avec le résultat « ACCEPTEE »
    Et l'alerte est « TRAITEE »
    # P4 — note évolutive et signature
    Étant donné l'organisme dépose ses notes signées par « RECUPERATION »
    Et le modèle de note du jeu
    Et « pharmacienne ATB » a un compte local et travaille depuis le réseau de l'organisme
    Quand « pharmacienne ATB » génère une note du modèle pour l'intervention
    Et « pharmacienne ATB » signe la note avec son mot de passe
    Alors la vérification de la note est « INTACTE », signée à la version 1
    Et « système du dossier de l'usager » consulte les dépôts en attente
    Et « système du dossier de l'usager » récupère le document du dépôt
    Et le document est un PDF
    # P5 — indicateurs et rapports
    Quand « pharmacienne ATB » produit le rapport « interventions de la semaine »
    Alors la réponse a le statut 200
    Et le rapport compte la ligne « Désescalade | Acceptée | 1 »
```

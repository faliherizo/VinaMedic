# 20 — Ligne du temps de l'usager : antibiotiques, cultures, analyses suivies

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-12 (DV-2.11) ; EF-34 (consultation consignée) — story [VM-08](../../../docs/stories/VM-08.md), [ADR 0049](../../../docs/adr/0049-ligne-du-temps-composee-a-la-lecture.md) | [`ligne-temps.json`](../resources/donnees/ligne-temps.json) | `EtapesLigneTemps`, `EtapesLigneTempsLaboratoire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Sur un même axe des jours, la ligne du temps de l'usager : ses séjours, ses antibiotiques (début,
fin), ses cultures préliminaires et finales avec leurs isolats, et ses analyses suivies — FSC, CRP, créatinine, dosages — dont
l'organisme désigne lui-même le catalogue (EF-12). Chaque consultation est consignée avant toute divulgation.

**Préparation.** Tenant neuf par scénario ; l'usager, son séjour, ses administrations, son hémoculture et sa CRP sont posés par
les dépôts des modules propriétaires, comme les poseraient les réceptions ADT, RAS et ORU (fonctionnalités 04, 16 et 17) ; la
ligne du temps est composée à la lecture, par l'API.

```gherkin
# language: fr
Fonctionnalité: Ligne du temps de l'usager

  Contexte:
    Étant donné un usager du tenant, admis le « 2026-10-30 »
```

## Composition au jour près (EF-12)

```gherkin
  Scénario: EF-12 — séjour, antibiotique, culture en deux versions et CRP sur le même axe des jours
    Étant donné « opératrice de la plateforme » a effectué « l'activation de la microbiologie du tenant » du jeu « ligne-temps »
    Et « PIP-TAZO » administrée par voie IV chaque matin des jours « 2026-11-02, 2026-11-03, 2026-11-04 »
    Et une hémoculture prélevée pour lui, reçue préliminaire puis finale, et son isolat
    Et la CRP suivie par l'organisme, mesurée pour lui
    Quand « pharmacienne ligne du temps » effectue « la ligne du temps de l'usager du 1er au 14 novembre 2026 » du jeu « ligne-temps »
    Alors la réponse a le statut 200
    Et l'en-tête « Cache-Control » vaut « no-store »
    Et le champ « $.sejours[0].jourAdmission » vaut « 2026-10-30 »
    Et le champ « $.antibiotiques[0].antimicrobien.code » vaut « PIP-TAZO »
    Et le champ « $.antibiotiques[0].debut » vaut « 2026-11-02 »
    Et le champ « $.antibiotiques[0].fin » vaut « 2026-11-04 »
    Et le champ « $.cultures[0].jourPrelevement » vaut « 2026-11-03 »
    Et le champ « $.cultures[0].versions[*].statut » vaut « ["PRELIMINAIRE","FINAL"] »
    Et le champ « $.cultures[0].versions[*].jourReception » vaut « ["2026-11-03","2026-11-05"] »
    Et le champ « $.cultures[0].isolats[0].sensibilites[0].interpretation » vaut « S »
    Et le champ « $.analyses[0].analyse.libelles['fr-CA'] » vaut « Protéine C réactive »
    Et le champ « $.analyses[0].mesures[0].jour » vaut « 2026-11-06 »
    Et le champ « $.analyses[0].mesures[0].valeur » vaut « <5 »

  Scénario: EF-12 — un antibiotique interrompu puis repris forme deux périodes
    Étant donné « PIP-TAZO » administrée par voie IV chaque matin des jours « 2026-11-02, 2026-11-03, 2026-11-06, 2026-11-07 »
    Quand « pharmacienne ligne du temps » effectue « la ligne du temps de l'usager du 1er au 14 novembre 2026 » du jeu « ligne-temps »
    Alors la réponse a le statut 200
    Et le champ « $.antibiotiques[*].debut » vaut « ["2026-11-02","2026-11-06"] »
    Et le champ « $.antibiotiques[*].fin » vaut « ["2026-11-03","2026-11-07"] »
```

## Consultation consignée et refus (EF-12, EF-34)

```gherkin
  Scénario: EF-34 — chaque consultation de la ligne du temps est consignée au journal de preuve
    Quand « pharmacienne ligne du temps » effectue « la ligne du temps de l'usager du 1er au 14 novembre 2026 » du jeu « ligne-temps »
    Alors la réponse a le statut 200
    Et la consultation « LIGNE_TEMPS » de l'usager est consignée au journal de preuve

  Scénario: EF-12 — l'usager d'un autre organisme est introuvable, et rien n'est consigné
    Quand « pharmacienne ligne du temps » d'un autre tenant effectue « la ligne du temps de l'usager du 1er au 14 novembre 2026 » du jeu « ligne-temps »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « suivi.patient-introuvable »
    Et aucune consultation de l'usager n'est consignée

  Scénario: EF-12 — sans sa permission, la ligne du temps est refusée
    Quand « microbiologiste » effectue « la ligne du temps de l'usager du 1er au 14 novembre 2026 » du jeu « ligne-temps »
    Alors la réponse a le statut 403

  Plan du Scénario: EF-12 — une fenêtre inversée ou de plus de 92 jours est refusée sur sa borne de fin
    Quand « pharmacienne ligne du temps » effectue « <fenêtre> » du jeu « ligne-temps »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « suivi.ligne-temps.periode-invalide »

    Exemples:
      | fenêtre                                               |
      | la ligne du temps de l'usager sur une fenêtre inversée |
      | la ligne du temps de l'usager sur plus de 92 jours     |

  Scénario: EF-12 — une date mal formée est nommée
    Quand « pharmacienne ligne du temps » effectue « la ligne du temps de l'usager à partir d'une date mal formée » du jeu « ligne-temps »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « du »

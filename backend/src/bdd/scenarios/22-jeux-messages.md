# 22 — Jeux de messages des systèmes sources : eClinibase, Med-Urge, Stat-Urgence

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-22 ; DV-2.21 (story [VM-20](../../../docs/stories/VM-20.md)) | [`jeux-messages.json`](../resources/donnees/jeux-messages.json) | `EtapesJeuxMessages`, `EtapesCommunes` |

**Ce que le client attend.** Un connecteur par système, **paramétré, pas codé**, et le jeu de messages de chaque système accepté :
eClinibase (ADT^A01, A02, A03, A04, A08, A11, A12, A13, A40), Med-Urge et Stat-Urgence (urgences : ADT^A04, A08, A03). GespharX et
Softmic sont éprouvés par les scénarios 16 et 17.

Chaque scénario configure le connecteur du système par l'API (système source, installation, types d'identifiant), puis rejoue son jeu
de messages dans l'ordre ; chaque message est acquitté avec l'issue attendue. Une fusion (A40) n'est jamais appliquée sans validation
humaine : elle est mise en exception, comme le prévoit l'architecture. Les versions exactes et segments Z restent à obtenir (Q-04).

```gherkin
# language: fr
Fonctionnalité: Jeux de messages des systèmes sources

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Acceptation du jeu de messages de chaque système (EF-22 ; DV-2.21)

```gherkin
  Plan du Scénario: Le jeu de messages de <système> est accepté sur son connecteur paramétré (EF-22)
    Étant donné la pilote configure le connecteur du système « <système> » du jeu
    Quand le moteur d'interface transmet, dans l'ordre, le jeu de messages de « <système> »
    Alors chaque message du jeu de « <système> » reçoit l'issue attendue
    Et les séjours reçus de « <système> » sont dans l'état attendu par le jeu

    Exemples:
      | système      |
      | eClinibase   |
      | Med-Urge     |
      | Stat-Urgence |
```

## Refus (isolation des connecteurs)

```gherkin
  Scénario: Un message adressé à un connecteur que la pilote n'a pas configuré est refusé
    Quand le moteur d'interface transmet le premier message de « Med-Urge » sans que son connecteur soit configuré
    Alors la réponse a le statut 404
```

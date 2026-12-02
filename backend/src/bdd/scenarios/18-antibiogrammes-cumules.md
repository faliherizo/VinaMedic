# 18 — Antibiogrammes cumulés : premier isolat, seuil minimal, exports

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-18 (DV-2.17) ; EF-03 — story [VM-14](../../../docs/stories/VM-14.md), [ADR 0046](../../../docs/adr/0046-antibiogramme-cumule-calcule-a-la-lecture.md) | [`antibiogrammes-cumules.json`](../resources/donnees/antibiogrammes-cumules.json) | `EtapesAntibiogrammesCumules`, `EtapesRequetes`, `EtapesCommunes`, `EtapesRapports` |

**Ce que le client attend.** Des antibiogrammes cumulés modulables (période, classe ATC, type de spécimen…) et exportables
(EF-18) : un seul isolat par usager et par organisme sur la période (premier isolat), un pourcentage de sensibilité publié
seulement au-delà du seuil minimal d'isolats fixé par l'organisme.

**Préparation.** Tenant neuf par scénario ; microbiologie activée par l'opératrice de la plateforme ; antimicrobiens du
référentiel ajoutés par l'API ; les antibiogrammes du jeu de référence de la fiche (§ 6), reçus au premier semestre 2026, sont
posés par le dépôt, avec ceux d'un autre organisme qui ne doivent jamais compter.

```gherkin
# language: fr
Fonctionnalité: Antibiogrammes cumulés modulables et exportables

  Contexte:
    Étant donné un tenant inscrit
    Et « opératrice de la plateforme » a effectué « l'activation de la microbiologie du tenant » du jeu « antibiogrammes-cumules »
    Et « pharmacienne cumul » a effectué « les antimicrobiens du référentiel » du jeu « antibiogrammes-cumules »
    Et les antibiogrammes reçus au premier semestre 2026, ceux d'un autre organisme compris
```

## Calcul et filtres (EF-18)

```gherkin
  Scénario: EF-18 — le cumul compte les premiers isolats et publie les pourcentages au-delà du seuil de l'organisme
    Étant donné « pharmacienne cumul » a effectué « un seuil minimal de 3 isolats » du jeu « antibiogrammes-cumules »
    Quand « lectrice cumul » effectue « le cumul du premier semestre 2026 » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 200
    Et le champ « $.seuilMinimal » vaut « 3 »
    Et le champ « $.premiersIsolats » vaut « 6 »
    Et le champ « $.organismes[0].isolats » vaut « 5 »
    Et le champ « $.cases[?(@.antimicrobien == 'CEFTRI')].pourcentageSensible » vaut « [60.0] »
    Et le champ « $.cases[?(@.antimicrobien == 'MERO')].pourcentageSensible » vaut « [100.0] »
    Et le champ « $.cases[?(@.antimicrobien == 'VANCO')].sousSeuil » vaut « [true] »

  Scénario: EF-18 — le cumul se module par classe ATC et type de spécimen
    Quand « lectrice cumul » effectue « le cumul du premier semestre 2026 des céphalosporines de 3e génération dans les urines » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 200
    Et le champ « $.premiersIsolats » vaut « 4 »
    Et le champ « $.cases » compte 1 élément
    Et le champ « $.cases[0].antimicrobien » vaut « CEFTRI »

  Scénario: EF-18 — une période inversée est refusée sur sa borne de fin
    Quand « lectrice cumul » effectue « le cumul d'une période inversée » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « microbiologie.cumul.periode-invalide »

  Scénario: EF-18 — une période trop longue est refusée
    Quand « lectrice cumul » effectue « le cumul d'une période de plus de deux ans » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « au » avec le code « microbiologie.cumul.periode-trop-longue »

  Scénario: EF-18 — une classe ATC mal formée est nommée
    Quand « lectrice cumul » effectue « le cumul d'une classe ATC mal formée » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « classeAtc » avec le code « microbiologie.cumul.classe-atc-invalide »
```

## Exports (EF-18)

```gherkin
  Scénario: EF-18 — l'export CSV porte la période dans son nom, son périmètre, la version des paramètres et les colonnes traduites
    Quand « pharmacienne cumul » effectue « l'export CSV du premier semestre 2026 » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « csv » de type « text/csv »
    Et le fichier exporté contient « Période;2026-01-01 → 2026-06-30 »
    Et le fichier exporté contient « Version des paramètres;0 »
    Et le fichier exporté contient « Organisme;Antimicrobien »

  Scénario: EF-18 — l'export Excel est un classeur
    Quand « pharmacienne cumul » effectue « l'export XLSX du premier semestre 2026 » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 200
    Et le fichier exporté est une pièce jointe « xlsx » de type « spreadsheetml »

  Scénario: EF-18 — un format d'export inconnu est refusé
    Quand « pharmacienne cumul » effectue « l'export PDF du premier semestre 2026 » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « format » avec le code « microbiologie.cumul.format-invalide »

  Scénario: EF-18 — la lecture du cumul ne donne pas le droit de l'exporter
    Quand « lectrice cumul » effectue « l'export CSV du premier semestre 2026 » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 403
```

## Paramètres du cumul (EF-18, EF-03)

```gherkin
  Scénario: EF-18 — le seuil minimal par défaut est celui de la norme, avec sa version
    Quand « lectrice cumul » effectue « les paramètres du cumul » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 200
    Et le champ « $.seuilMinimal » vaut « 30 »
    Et l'en-tête « ETag » vaut « "0" »

  Scénario: EF-03 — une seconde définition sur la même version est refusée
    Étant donné « pharmacienne cumul » a effectué « un seuil minimal de 3 isolats » du jeu « antibiogrammes-cumules »
    Quand « pharmacienne cumul » effectue « un seuil minimal de 5 isolats sur la version initiale » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « commun.conflit.modification-concurrente »

  Scénario: EF-03 — définir les paramètres exige la version lue
    Quand « pharmacienne cumul » effectue « un seuil minimal de 5 isolats sans version lue » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 428

  Scénario: EF-18 — un seuil nul est refusé sur son champ
    Quand « pharmacienne cumul » effectue « un seuil minimal nul » du jeu « antibiogrammes-cumules »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « seuilMinimal » avec le code « microbiologie.cumul.seuil-invalide »

# ADR 0056 — Corrélations consommation ↔ résistance ↔ événements, par niveau et période, coefficient de Pearson

- **Statut :** Accepté · **Date :** 2026-12-01 · **Story :** [VM-16](../stories/VM-16.md) · **Exigences :** EF-27 (DV-2.26)

## Contexte
DV-2.26 demande des corrélations entre les profils de résistance et la consommation, entre la consommation et la survenue
d'infections nosocomiales « comme le *C. difficile* », et « selon divers niveaux (unités de soins, installations) ». Les trois
calculs existent : consommation (VM-07, ADR 0047), antibiogramme cumulé au premier isolat (VM-14, ADR 0046). Aucune référence
fonctionnelle ne peut être figée dans le code (ADR 0005) : *C. difficile* est une valeur du catalogue des organismes du tenant.

## Options
1. **Série chronologique par niveau** (installation ou unité × mois ou trimestre), mesures côte à côte, et coefficient de corrélation
   de Pearson sur les points complets, nombre de points affiché.
2. **Régression ou modèle à décalage** (consommation du trimestre précédent) : plus juste épidémiologiquement, mais une hypothèse
   de délai que l'organisme doit fixer et que le devis ne demande pas.
3. **Export brut** vers un outil statistique : ne répond pas à « la solution doit permettre ».

## Décision
**Option 1**, livrée comme **cinquième type de rapport** (`CORRELATION`, une source de plus : ADR 0055, OCP) :
- **Points** : pour chaque période (≤ 12) et chaque niveau (≤ 10, sinon 422 « resserrez les filtres ») : DOT pour 1 000 jours-présence
  (filtres molécules et classes ATC), % R regroupé sur les organismes × antimicrobiens retenus (premiers isolats, VM-14), incidence
  des **organismes événements** choisis par la personne (filtre `evenements`, ex. la valeur *C. difficile* de son catalogue) pour
  10 000 jours-présence.
- **Seuil de publication** (VM-14, R-8) respecté : un % R dont une case n'atteint pas le seuil du tenant est **non calculable** et le
  point est exclu de la corrélation.
- **Coefficient** de Pearson calculé dans le domaine sur les points complets, publié à partir de 3 points et d'une variance non nulle,
  toujours avec son nombre de points ; l'écran rappelle qu'une corrélation n'est pas une causalité.
- Ports publiés : `ResistancesCumulees` reçoit le périmètre (installations, unités) et compte les premiers isolats par organisme.

## Conséquences
- (+) Aucune donnée copiée : tout se recalcule à la lecture depuis les calculs livrés ; aucun organisme figé.
- (−) Coût : jusqu'à 12 × 10 × 2 calculs d'antibiogramme cumulé par rapport ; borné, mesuré par le plan `vm16` (SLO T1 « rapport ad
  hoc »).
- (−) Les événements sont des **isolats en culture** : un résultat de toxine sans culture (module `laboratoire`) n'est pas compté ;
  nommé en dette (VM-16b) avec le décalage temporel (option 2) — **levées par l'[ADR 0059](0059-evenements-sans-culture-et-correlation-decalee.md)**.

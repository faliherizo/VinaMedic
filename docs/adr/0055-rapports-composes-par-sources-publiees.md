# ADR 0055 — Rapports composés à la lecture par des sources publiées, exports CSV / XLSX / PDF-A

- **Statut :** Accepté · **Date :** 2026-12-01 · **Story :** [VM-15](../stories/VM-15.md) · **Exigences :** EF-04 à EF-07

## Contexte
DV-2.4 à 2.6 demandent des rapports préconfigurés et ad hoc, « en temps réel », triés selon plusieurs paramètres, graphiques et
exportables, sur la consommation, les alertes, les interventions et la résistance. Ces calculs existent déjà dans leurs modules
(ADR 0046, 0047, 0048, 0052) ; un module ne lit un autre que par ses ports publiés (règle 5).

## Options
1. **Entrepôt de rapports** alimenté par des événements (copie dénormalisée) : rapide à lire, mais une seconde vérité à tenir à jour
   et à purger avec la rétention.
2. **Composition à la lecture** : `rapport` appelle les ports publiés des sources ; chaque type de rapport est une **stratégie**
   (`SourceRapport`) inscrite au registre ; le résultat est un tableau typé, rendu à l'écran, en graphique et dans trois formats.
3. **Générateur de requêtes libres** (SQL composé à partir des filtres) : souple, mais contourne l'isolation des modules et ouvre
   l'injection.

## Décision
**Option 2.** Quatre sources livrées (consommation, alertes, interventions, résistance), chacune déclarant ses filtres admis et ses
regroupements ; un type nouveau s'ajoute par une source de plus (OCP). Modèles préconfigurés : critères enregistrés (période fixe
ou glissante de N jours), exécutés par toute personne qui a `rapport.executer`. Bornes : période ≤ 366 jours, ≤ 2 000 lignes
(`@LectureComposeeBornee`, ADR 0050), 422 au-delà. Exports par stratégie `FormatExport` : CSV (UTF-8 avec BOM, `;`, neutralisation
des formules), XLSX (Apache POI, en-tête figé, filtre automatique), PDF/A-2b balisé (moteur de tableau de l'ADR 0028, repris dans
`commun/infrastructure/pdf`). Le graphique est dessiné par le client à partir du tableau, qui reste affiché (alternative textuelle).

## Conséquences
- (+) Une seule vérité par indicateur : l'écran du module et le rapport donnent le même chiffre.
- (+) Aucune donnée nominative : les sources rendent des agrégats.
- (−) Un rapport lourd coûte le calcul de sa source à chaque exécution ; mesuré par le plan `vm15` (SLO T1 : 2 s).
- (−) Pas de planification ni d'envoi périodique dans cette story (à venir avec VM-16 ou une story dédiée).

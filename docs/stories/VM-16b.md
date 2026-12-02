# VM-16b — Suites des corrélations : événements sans culture et décalage d'une période

Exigence : **EF-27** (DV-2.26). Modules : `laboratoire`, `rapport`, client. Suite de [VM-16](VM-16.md) ; décision :
[ADR 0059](../adr/0059-evenements-sans-culture-et-correlation-decalee.md).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | À la réception, une observation dont le code se traduit dans le catalogue désigné pour `laboratoire.analyses-evenement` et dont la valeur (OBX-5.1) se traduit dans celui désigné pour `laboratoire.resultats-positifs` est retenue comme événement de la version (au plus 20, sans doublon) ; sans l'une des deux désignations, rien n'est retenu | `CommandesLaboratoireTest`, `LaboratoireValeursTest` |
| CA-2 | Les événements sont persistés (`version_resultat.evenements`, changeset neuf) ; la lecture ne retient que la version courante prélevée dans la fenêtre `[début, fin[`, le tenant exact et les analyses demandées, et marque le lot dépassé au-delà de la limite | `LectureEvenementsContrat` (doublure et PostgreSQL) |
| CA-3 | Le port publié `EvenementsLaboratoire` compte le premier événement de chaque usager par analyse ; sur une installation ou une unité, seul compte le résultat dont le séjour était présent dans une unité retenue au prélèvement (début inclus, fin exclue) ; au-delà des bornes, `depasse` | `CompterEvenementsTest`, `EvenementsLaboratoireAdaptateurTest`, BDD 12 |
| CA-4 | Le filtre `evenements` propose les organismes puis les analyses d'événement désignées ; l'incidence des corrélations additionne isolats en culture et toxines positives ; un lot de toxines dépassé refuse le rapport (422) | `ValeursFiltreEtExportModeleControllerTest`, `SourceCorrelationTest`, BDD 12 |
| CA-5 | Deux synthèses de plus : corrélations à décalage d'une période (consommation en t − 1, mesure en t, par niveau), avec leur nombre de points ; un niveau absent d'une période ne forme aucun couple ; libellées fr/en (écran, PDF) | `CorrelationTest`, `SourceCorrelationTest`, `PageRapports.test.tsx`, BDD 12 |

## 2. Conception

```mermaid
sequenceDiagram
  participant H as integration (ORU)
  participant L as laboratoire
  participant R as rapport (CORRELATION)
  participant P as parcours
  H->>L: résultat (OBX code + valeur)
  L->>L: traduire : analyse d'événement ∧ valeur positive → Classement.evenements
  R->>L: EvenementsLaboratoire.compter(tranche, analyses, périmètre)
  L->>P: PresencesUnites (unités du niveau)
  L-->>R: premiers événements par analyse (ou depasse)
  R->>R: incidence = isolats + toxines ; Pearson immédiat et décalé
```

- **OWASP** : aucune route nouvelle ; identifiants mal formés sans effet ; lectures bornées ; tenant par `PorteeLocataire` (RLS).
- **Écart nommé** : un même épisode choisi à la fois comme organisme et comme analyse est compté par chaque source.

## 3. Essais

Domaine (`Classement`, `PointCorrelation.decales`, 100 %), traduction à la réception, gestionnaire de compte (5), contrat de lecture
(5 × 2), port publié sur PostgreSQL, source des corrélations (+4), dimension des événements (API), BDD `12-rapports.md` (+3), Vitest
(synthèses décalées), spec e2e `vm16-correlations` complétée (synthèse décalée affichée) — compilée, jouée en fin de série.

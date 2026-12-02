# VM-15b — Suites des rapports

Exigences : **EF-04** (DV-2.3), **EF-06** (DV-2.5), **EF-07** (DV-2.6). Module : `rapport`, client. Suite de [VM-15](VM-15.md)
([ADR 0055](../adr/0055-rapports-composes-par-sources-publiees.md)) : lève les trois écarts nommés à sa livraison.

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | `GET /api/v1/rapport/filtres/{filtre}/valeurs` rend les valeurs proposées à un filtre et leurs libellés par langue, lues dans les référentiels du tenant par les ports publiés : installations et unités (« Installation — Unité »), molécules et antimicrobiens testés, classes ATC, organismes et organismes événements (catalogues du laboratoire), règles de dépistage, types d'intervention en vigueur ; filtre inconnu : 400 nommant `filtre` (`rapport.filtre.inconnu`) ; lecture permise à `rapport.executer` ou `rapport.modeles.administrer` | `ValeursFiltreEtExportModeleControllerTest`, BDD 12 (4 scénarios) |
| CA-2 | Les filtres de l'écran des rapports et de la modale des rapports préconfigurés sont des cases à cocher natives de 44 px, plutôt que des codes saisis ; au-delà de 8 valeurs, une recherche sans accents ni casse masque les cases sans les décocher ; une valeur choisie que le référentiel ne propose plus reste affichée et cochée sous sa valeur brute ; un refus du serveur est relié au groupe (`aria-describedby`) ; axe-core à 0 dans chaque état | `PageRapports.test.tsx`, `PageModelesRapport.test.tsx`, e2e `vm15-rapports` |
| CA-3 | Quand le tableau compte plusieurs mesures, le graphique propose de choisir celle qu'il trace (la première par défaut) ; une seule mesure : aucun choix | `graphique.test.ts`, `PageRapports.test.tsx` |
| CA-4 | Un rapport préconfiguré s'exporte par `GET /api/v1/rapport/modeles/{id}/export?format=` : la période glissante est résolue par le serveur au jour de l'export, comme à l'exécution, et non plus par le client ; modèle d'un autre tenant : 404 ; sans `rapport.executer` : 403 | `ValeursFiltreEtExportModeleControllerTest`, BDD 12 (3 scénarios), `RapportGatewayHttp.test.ts` |

## 2. Conception

- **Dimensions** : port `ValeursDimension` (`dimensions()`, `valeurs(locataire, dimension)`) dans `rapport.application.port`, un
  adaptateur par source publiée (`rapport.infrastructure.dimension.adaptateur`) ; le gestionnaire `ListerValeursFiltreGestionnaire`
  choisit l'adaptateur qui déclare la dimension (ajouter une dimension = ajouter un adaptateur, OCP). Lecture bornée par le
  référentiel du tenant (`@ReferentielBorne`).
- **Export d'un modèle** : `ExporterModeleRapportGestionnaire` résout le modèle et sa période comme `ExecuterModeleRapportGestionnaire`,
  puis délègue à `ExporterRapportGestionnaire.exporter` (mêmes formats, mêmes bornes, même nom de fichier).
- **Client** : règle de recherche déplacée dans `commun/domaine/regle/rechercheOptions` (partagée avec l'antibiogramme cumulé) ;
  composant `CasesValeursFiltre` ; `SourceExport` (critères ad hoc ou identifiant de modèle) ; règle `mesuresDu` /
  `graphiqueDu(tableau, mesure)`. La règle `criteresDuModele` (période résolue côté client) est retirée.
- **Sécurité** : deux routes ajoutées à `ReglesAccesRapport` et à la matrice du pentest ; tenant issu du jeton, 404 hors tenant.

## 3. Essais

API (11), BDD `12-rapports.md` (+7 scénarios), Vitest + axe (rapport : 81 essais, 100 % lignes), spec e2e `vm15-rapports`
complétée (export d'un modèle ; filtres cochés) — compilée, jouée en fin de série ; plan JMeter `vm15` : deux lectures de valeurs
et l'export d'un modèle ; lignes SLO ajoutées.

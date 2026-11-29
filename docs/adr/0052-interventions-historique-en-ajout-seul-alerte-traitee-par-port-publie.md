# ADR 0052 — Interventions : historique en ajout seul projeté, catalogues désignés, alerte « traitée » par un port publié de `decision`

- **Statut :** Accepté (28 novembre 2026) · **Sert :** EF-13 (DV-2.12) ; EF-03, EF-11, EF-34 · **Story :** [VM-12](../stories/VM-12.md)
- **Applique sans dérogation :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md), [ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md),
  [ADR 0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md), [ADR 0040](0040-edition-concurrente-verrou-optimiste.md),
  [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md)

## Contexte
EF-13 exige une intervention **typée**, son **résultat** (acceptée, refusée, sans réponse), un **suivi daté** et un **historique
immuable**. Le dossier d'analyse range les types et les résultats parmi les **catalogues** du tenant
([08_referentiels_dynamiques §1](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md)) et fait
répondre une intervention à une alerte (`ALERTE ||--o| INTERVENTION`, MCD) : la séquence S2 crée l'intervention sous `If-Match`
portant la version de l'alerte, 409 si l'alerte a changé, puis « alerte close ». VM-10 a laissé la transition `TRAITEE` dans
le domaine de `decision`, sans route ni appel. Quatre questions : (1) comment rendre l'historique immuable tout en filtrant la
liste sur l'état courant ; (2) qu'est-ce qui est code et qu'est-ce qui est donnée ; (3) comment `intervention` fait passer une
alerte de `decision` à « traitée » sans franchir l'isolation des modules ni créer de cycle ; (4) où laisser la piste d'audit.

## Options
**Historique.** (a) Agrégat modifiable, journal à part (`audit`) : la donnée clinique serait réécrite et seule la copie du journal
ferait foi. (b) **Entrées en ajout seul, état courant projeté** sur la ligne de l'intervention dans la même écriture
conditionnelle : l'historique fait foi, la projection sert les filtres indexés. (c) Historique seul, état recalculé à chaque
lecture : liste non indexable (filtre « en attente », par résultat).

**Résultat.** (i) Énumération (`ACCEPTEE`, `REFUSEE`, `SANS_REPONSE`) : contraire au §1 des référentiels et à l'ADR 0005.
(ii) **Catalogue désigné** par le tenant (rôle `intervention.resultats`), comme les types (`intervention.types`) ; « en attente »
= aucun résultat consigné, sans valeur réservée.

**Alerte traitée.** (α) `intervention` lit l'alerte (`AlertesUsagers`) et publie un événement que `decision` écoute de façon
synchrone pour la clore : `decision` dépendrait d'`intervention` (événement) et `intervention` de `decision` (port) — **cycle
entre modules**, interdit (`ArchitectureTest`, règle 8). (β) Événement seul, `decision` écoute et peut lever une exception qui
annule l'intervention : un écouteur qui oppose son veto rend le flux implicite (l'appelant ignore qu'une alerte conditionne
son écriture) et l'erreur d'une alerte inconnue n'apparaît qu'à l'exécution. (γ) **Port de commande publié par `decision`**
(`TraitementAlertes`), appelé dans l'**unité de travail** d'`intervention` (ADR 0012) : dépendance unique `intervention →
decision`, contrat explicite et doublé en test, refus métier propagés (codes stables de `decision`).

**Audit.** (A) Journal de configuration (ADR 0013) : réservé à la configuration, interdit aux commandes cliniques
(`JournalConfigurationArchitectureTest`). (B) **Journal de preuve** d'`audit` (consultations sensibles), alimenté par un
événement neutre consigné de façon synchrone, sans contenu clinique.

## Décision
- **(b)** — `intervention.entree` (rang, nature, date, instant, auteur, valeurs, motif) en **ajout seul** ; l'état courant (type,
  résultat, recommandation, dernier suivi, nombre d'entrées, révision) est réécrit sur `intervention.intervention` par une mise à
  jour conditionnelle sur la version lue (`UPDATE … WHERE version = :lue`, ADR 0040), suivie de l'insertion de l'entrée dans la
  même transaction. Une **correction** est une entrée `CORRECTION` **motivée** qui doit changer une valeur ; l'entrée corrigée
  reste lisible. Défense en profondeur comme l'ADR 0041 : `SELECT, INSERT` seulement sur les entrées, `UPDATE` limité aux
  colonnes de la projection, déclencheurs refusant réécriture, suppression et troncature hors portée plateforme (destruction
  d'un tenant, ADR 0017) et hors archivage de rétention ; entrée datée après aujourd'hui refusée.
- **La nature d'une entrée** (`CONSIGNATION`, `SUIVI`, `CORRECTION`) est un **invariant fermé du code** : elle décrit l'opération
  sur l'historique, pas l'intervention ; types et résultats restent des données.
- **(ii)** — types et résultats : valeurs **en vigueur** des catalogues que le tenant désigne (`POST /api/v1/referentiels/designations`,
  rôles `intervention.types` et `intervention.resultats`), vérifiées par les ports publiés du `referentiel` ; libellés résolus
  à la lecture ; sans désignation : 422 `intervention.parametres.catalogues-non-designes`.
- **(γ)** — nouveau port `decision.application.port.TraitementAlertes#traiter(locataire, alerteId, patientId, modification)`,
  implémenté par `TraitementAlertesAdaptateur` qui délègue à `TraiterAlerteGestionnaire` (`Alerte.traiter`, déjà au domaine) :
  alerte d'un autre usager → `AlerteIntrouvable` (404, indistinct d'une alerte absente), alerte close → `EtatAlerteIncompatible`
  (409), version dépassée → `ModificationConcurrente` (409 nommant l'auteur). **Autorisation** : clore une alerte reste une
  décision de `decision`, prise par `TraiterAlerteGestionnaire` (couche application) : il exige `decision.alertes.traiter` des
  permissions de la personne de la requête, lues par le port `decision.application.port.PermissionsPersonne` (adaptateur
  `infrastructure/session/adaptateur/PermissionsPersonneAdaptateur`, permissions résolues côté serveur, ADR 0007), sinon
  `TraitementAlerteInterdit` (403) avant toute lecture : la permission `intervention.creer` seule ne change jamais l'état d'une
  alerte. Fichiers **nouveaux** seulement dans `decision` (ports, commande, gestionnaire, adaptateurs, configuration). `intervention` déclare son `UniteDeTravail` (ADR 0012) : alerte
  close, intervention ajoutée et piste d'audit forment un tout ; toute exception annule l'ensemble. Second rideau : index unique
  partiel « une intervention par alerte ».
- **(B)** — `InterventionJournalisee(locataire, acteur, intervention, patient, nature)` est consigné par `audit`
  (`INTERVENTION_CONSIGNEE`, `INTERVENTION_SUIVIE`, `INTERVENTION_CORRIGEE`) dans la transaction de l'écriture ; ni
  recommandation, ni commentaire, ni motif n'y figurent (ils restent dans l'historique de l'intervention, sous RLS).
- **Rétention** : catégorie `INTERVENTIONS`, famille **clinique** (protégée : archivée puis disposée sur approbation, jamais
  détruite directement), 1 à 100 ans, sans durée par défaut ; l'échéance court depuis la dernière activité (`modifie_le`).

**Couche application.** Les collaborateurs partagés par plusieurs cas d'utilisation du module (`Ecritures` : dépôt, piste d'audit,
horloge, unité de travail ; `Habillage` : libellés et noms des lectures) vivent dans `application.service`, comme les lectures
composées de `suivi` (ADR 0050) ; le guide [06](../architecture/06-guide-ddd-clean-cqrs.md) l'inscrit.

**Client.** L'écran lit l'alerte à traiter par l'API de `decision` (`GET /api/v1/decision/alertes/{id}` : version, règle) dans sa
propre passerelle, sans importer le module `decision` du client ; la clé de cache des alertes du tenant est une convention partagée,
invalidée après une consignation.

## Conséquences
- (+) Rien ne disparaît ni ne se réécrit : une décision clinique erronée se corrige par une entrée motivée, nommée et datée.
- (+) Aucun cycle : `intervention → decision` (port), `audit → intervention` (événement) ; `decision` ignore `intervention`.
- (+) Liste filtrée sur l'état courant par index, sans recalcul de l'historique.
- (−) La projection peut, en théorie, diverger de l'historique si une écriture hors application la modifiait : seul le
  propriétaire de la base le peut (portée plateforme), ce qui relève du contrôle d'exploitation (ADR 0041).
- (−) Une alerte se clôt par l'intervention même si le module `decision` est désactivé pour le tenant (le port ne consulte pas
  l'activation) ; l'écran ne propose l'alerte que depuis sa liste.
- (−) `intervention` dépend des codes d'erreur de `decision` dans ses réponses (404/409 `decision.alerte.*`) : assumé, ils
  décrivent l'alerte, pas l'intervention.
- Les notes évolutives et la signature (VM-13) s'attacheront à l'intervention sans toucher à son historique.

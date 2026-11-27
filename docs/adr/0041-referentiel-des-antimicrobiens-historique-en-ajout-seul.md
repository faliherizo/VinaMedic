# ADR 0041 — Référentiel des antimicrobiens : module `pharmacie`, historique en ajout seul, verrou optimiste

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-01](../stories/VM-01.md) · **Précise :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md)

## Contexte
VM-01 introduit le référentiel des antimicrobiens : molécule, code ATC, abréviation locale (EF-02), DDD de référence de l'OMS
**datée par voie** (EF-19 : tout seuil ou définition est une donnée versionnée), sélection datée des molécules « sous
surveillance » (EF-24). `consommation` (DDD/1 000 jours-présence) et `decision` (alertes) liront ce référentiel à la date des
administrations : une DDD ou une période perdue, réécrite ou chevauchante fausse des indicateurs déjà publiés.

La revue d'architecture de la première version a relevé : historique réécrit à chaque commande (collections d'éléments
Hibernate supprimées puis réinsérées), écritures concurrentes perdues sans erreur, `DELETE` accordé au rôle applicatif sur
l'historique, voies et unités en texte libre, dates passées admises.

## Options
1. **Catalogue générique du `referentiel`** : un catalogue « antimicrobiens » dont les valeurs portent la DDD et la surveillance
   en attributs JSON. Écartée : la DDD a une **structure** (voie × date d'effet × quantité × unité) et des **invariants**
   (une par voie et par date, jamais réécrite ; périodes sans chevauchement) que des attributs non typés ne garantissent pas ; le
   port publié (« DDD en vigueur le *j* pour la voie *v* ») serait une requête JSON non indexée.
2. Agrégat dans `referentiel` : mélangerait au socle générique un modèle propre à l'antibiogouvernance, que `consommation` et
   `decision` consomment.
3. **Module `pharmacie`** (architecture de la solution §3), agrégat `Antimicrobien`, catalogues génériques réutilisés pour les
   **voies** et les **unités**. Retenue.

Pour l'écriture de l'historique : (a) collections d'éléments JPA réécrites — écartée (effacement-réinsertion, perte en
concurrence) ; (b) **entités dédiées en ajout seul** + verrou optimiste — retenue.

Pour les dates : (i) toute date admise — écartée, une saisie rétroactive réécrirait des indicateurs passés ; (ii) **au plus tôt
aujourd'hui** (fuseau du tenant, horloge injectée) — retenue ; la correction d'une erreur passée sera une commande explicite,
journalisée et motivée, d'une story ultérieure.

## Décision
- **Module `pharmacie`** : agrégat `Antimicrobien` (code local immuable, `Libelles` limités aux langues du produit fr-CA / en-CA,
  `Abreviation`, `CodeAtc` dont la classe est le niveau 4), `DddReference` par voie et date, `PeriodeSurveillance` [début, fin).
- **Voies et unités** : codes de valeurs des catalogues du `referentiel` que le tenant **désigne** dans les paramètres de la
  pharmacie (`pharmacie.parametres`, même patron que `ParametresLaboratoire.Designation`) ; vérifiés par le port publié
  `ValeursCatalogue` (valeur en vigueur, non suspendue). Sans désignation : 400 `pharmacie.parametres.incomplets` sur le champ.
- **Historique en ajout seul** :
  - entités `DddReferenceJpa` et `PeriodeSurveillanceJpa` (`@Immutable`), insérées par `persist` ; la clôture d'une période est
    une mise à jour ciblée `SET fin = ? WHERE fin IS NULL` ;
  - privilèges du rôle applicatif : `SELECT, INSERT` sur `ddd_reference` et `periode_surveillance`, `UPDATE (fin)` seulement
    sur la seconde, aucun `DELETE` ;
  - déclencheur `pharmacie.refuser_reecriture_historique` : refuse toute suppression ou modification, même au propriétaire,
    sauf la pose unique de la fin d'une période en cours et la destruction d'un tenant par la fonction de plateforme
    (portée `plateforme`, ADR 0017) ;
  - index unique partiel `(locataire_id, antimicrobien_id) WHERE fin IS NULL` : une seule période en cours, même en concurrence.
- **Verrou optimiste** : colonne `antimicrobien.version` (`@Version`) ; chaque écriture vérifie la version lue par l'agrégat puis
  la fait avancer (`OPTIMISTIC_FORCE_INCREMENT`) ; une version dépassée ou une écriture concurrente validée avant répond 409
  `pharmacie.antimicrobien.modifie-entretemps`. Le mécanisme transversal `If-Match` de VM-03 s'y alignera.
- **Dates** : DDD, entrée et sortie de surveillance au plus tôt aujourd'hui (`DateEffet.auPlusTotLe`) ; fin de période
  postérieure au début (400 `pharmacie.surveillance.date-invalide`, plus de 500 sur la clé primaire).
- **Lectures sans agrégat** (CQRS, ADR 0003) : liste paginée et port publié `ReferentielAntimicrobiens` en SQL (`JdbcClient`),
  nombre constant de requêtes par page, état « à une date » calculé par la base.

## Conséquences
- (+) Aucune DDD ni période ne peut disparaître ni changer après coup, ni par le code, ni par une requête manuelle du
  propriétaire : les indicateurs passés sont reproductibles.
- (+) Deux écritures concurrentes : l'une passe, l'autre reçoit 409 — jamais de perte silencieuse (essai `ConcurrencePharmacieTest`).
- (+) Aucune liste figée : voies et unités restent des données du tenant (ADR 0005).
- (−) Une DDD saisie par erreur ne se corrige pas : une révision datée de demain la remplace pour l'avenir ; la correction du
  passé attend une commande dédiée (journalisée, motivée).
- (−) Libellés limités à fr-CA et en-CA (langues du produit) ; une troisième langue demandera un changeset.
- (−) Deux styles de persistance dans le module : JPA pour les écritures, SQL pour les lectures (assumé par l'ADR 0009).

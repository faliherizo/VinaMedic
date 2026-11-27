# ADR 0041 — Référentiel des antimicrobiens : module `pharmacie`, historique en ajout seul

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-01](../stories/VM-01.md) · **Précise :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md) · **Applique sans dérogation :** [ADR 0040](0040-edition-concurrente-verrou-optimiste.md)
- **Écart déclaré** à l'[architecture de la solution §3](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md)
  (voir « Écart à l'architecture de la solution » ci-dessous).

## Contexte
VM-01 introduit le référentiel des antimicrobiens : molécule, code ATC, abréviation locale (EF-02), DDD de référence de l'OMS
**datée par voie** (EF-19 : tout seuil ou définition est une donnée versionnée), sélection datée des molécules « sous
surveillance » (EF-24). `consommation` (DDD/1 000 jours-présence) et `decision` (alertes) liront ce référentiel à la date des
administrations : une DDD ou une période perdue, réécrite ou chevauchante fausse des indicateurs déjà publiés.

La revue d'architecture de la première version a relevé : historique réécrit à chaque commande (collections d'éléments
Hibernate supprimées puis réinsérées), écritures concurrentes perdues sans erreur, `DELETE` accordé au rôle applicatif sur
l'historique, voies et unités en texte libre, dates passées admises ; la contre-revue, un traitement du conflit propre au module
alors que l'ADR 0040 l'interdit.

## Options
1. **Catalogue générique du `referentiel`** : un catalogue « antimicrobiens » dont les valeurs portent la DDD et la surveillance
   en attributs JSON. Écartée : la DDD a une **structure** (voie × date d'effet × quantité × unité) et des **invariants**
   (une par voie et par date, jamais réécrite ; périodes sans chevauchement) que des attributs non typés ne garantissent pas ; le
   port publié (« DDD en vigueur le *j* pour la voie *v* ») serait une requête JSON non indexée.
2. **Agrégat dans `referentiel`** (lecture littérale du §3, qui y range EF-02 et EF-24) : mélangerait au socle générique — hérité
   de PCI, sans connaissance de l'antibiogouvernance — un modèle propre au médicament, avec ses invariants, son port publié et ses
   consommateurs (`consommation`, `decision`). Écartée.
3. **Module `pharmacie`**, agrégat `Antimicrobien`, catalogues génériques réutilisés pour les **voies** et les **unités**. Retenue.

Pour l'écriture de l'historique : (a) collections d'éléments JPA réécrites — écartée (effacement-réinsertion, perte en
concurrence) ; (b) **entités dédiées en ajout seul**, sous le verrou optimiste commun — retenue.

Pour les dates : (i) toute date admise — écartée, une saisie rétroactive réécrirait des indicateurs passés ; (ii) **au plus tôt
aujourd'hui** — retenue, dans le code **et** en base ; la correction d'une erreur passée sera une commande explicite,
journalisée et motivée, d'une story ultérieure.

## Écart à l'architecture de la solution
Le §3 de l'architecture de la solution range la terminologie locale et la sélection des antibiotiques surveillés (EF-02, EF-24)
dans `referentiel`, et réserve à `pharmacie` les ordonnances et administrations (EF-25, EF-26). VM-01 place le **référentiel des
antimicrobiens** dans `pharmacie`. Justification :
- `referentiel` reste générique (catalogues, correspondances de codes) : il fournit à VM-01 les **voies** et les **unités**
  (catalogues désignés), ce qui est exactement son rôle au §3 ; EF-02 (terminologie configurable) y reste servi pour tout le reste ;
- l'antimicrobien porte des invariants métier (DDD datée par voie, périodes de surveillance) et un port publié lu par
  `consommation` et `decision` ; le loger dans le module qui recevra les administrations (VM-04) garde ensemble la molécule et ses
  administrations, sans dépendance de `pharmacie` vers un modèle d'antibiogouvernance logé dans le socle ;
- le dossier d'analyse n'est pas modifié (il fait foi sur le besoin) ; cet ADR fait foi sur la solution et en porte l'écart.

## Décision
- **Module `pharmacie`** : agrégat `Antimicrobien` (code local immuable, `Libelles` limités aux langues du produit fr-CA / en-CA,
  `Abreviation`, `CodeAtc` dont la classe est le niveau 4), `DddReference` par voie et date, `PeriodeSurveillance` [début, fin).
- **Voies et unités** : codes de valeurs des catalogues du `referentiel` que le tenant **désigne** dans les paramètres de la
  pharmacie (`pharmacie.parametres`, même patron que `ParametresLaboratoire.Designation`) ; vérifiés par le port publié
  `ValeursCatalogue` (valeur en vigueur, non suspendue). Sans désignation : 400 `pharmacie.parametres.incomplets` sur le champ.
- **Édition concurrente : le mécanisme commun de l'ADR 0040, sans traitement propre au module.**
  - `Antimicrobien` et `ParametresPharmacie` portent une `Revision` (version, auteur, instant ; colonnes `version`,
    `modifie_par`, `modifie_le`) ; chaque écriture la fait succéder (`Revision.succeder`, +1) sur la `Modification` préparée à la
    version lue ; une version dépassée lève `ModificationConcurrente` (409 `commun.conflit.modification-concurrente` nommant
    l'auteur par `AnnuaireAuteurs`).
  - `GET /api/v1/pharmacie/antimicrobiens/{id}` et `GET /api/v1/pharmacie/parametres` rendent `ETag` ; la liste porte la
    `version` de chaque antimicrobien ; `PUT /api/v1/pharmacie/antimicrobiens/{id}` et `PUT /api/v1/pharmacie/parametres`
    exigent `If-Match` (`VersionTraducteur` : 428 sans version ou `*`, 400 sur `If-Match` illisible), et rendent le nouvel `ETag`.
  - Les **ajouts** (DDD, entrée et sortie de surveillance) sont préparés sur la version relue par le gestionnaire : ils n'exigent
    pas `If-Match` (rien n'est écrasé), mais une écriture concurrente sur le même antimicrobien lève aussi `ModificationConcurrente`.
  - **Mécanisme réel du verrou** : chaque écriture commence par `UPDATE pharmacie.antimicrobien SET version = :nouvelle,
    modifie_par = …, modifie_le = … WHERE locataire_id = … AND id = … AND version = :lue` (`PharmacieEcritureSql`), dans la
    transaction de l'adaptateur. Cette mise à jour **verrouille la ligne** jusqu'à la validation : une seconde écriture
    concurrente attend, puis, en READ COMMITTED, réévalue sa condition sur la version validée et ne modifie aucune ligne ;
    l'adaptateur relit alors la révision courante (`REVISION_COURANTE`) et lève `ModificationConcurrente` nommant son auteur
    (ou `AntimicrobienIntrouvable` si la ligne n'existe pas), sans rien insérer. Pas de `@Version` Hibernate : l'entité
    `AntimicrobienJpa` n'est qu'insérée et lue (colonnes `updatable = false`), si bien que doublure et adaptateur avancent la
    version de 1 exactement (contrat `AntimicrobienRepositoryContrat`). Paramètres : même patron (`DESIGNATION`,
    `REVISION_PARAMETRES`), la ligne vide du tenant (version 0) étant créée au besoin.
- **Historique en ajout seul**, défense en profondeur :
  - entités `DddReferenceJpa` et `PeriodeSurveillanceJpa` (`@Immutable`), insérées par `persist` ; la clôture d'une période est
    une mise à jour ciblée `SET fin = ? WHERE fin IS NULL` ; dépôts Spring Data réduits à `Repository` (lecture, aucune méthode
    `delete*` exposée) ;
  - privilèges du rôle applicatif : `SELECT, INSERT` sur `ddd_reference` et `periode_surveillance`, `UPDATE (fin)` seulement
    sur la seconde, aucun `DELETE` ni `TRUNCATE` ; sur `antimicrobien`, `UPDATE` limité aux colonnes modifiables (libellés,
    abréviation, code ATC, révision) : le code, le tenant et l'identifiant ne se modifient pas ;
  - déclencheur `pharmacie.refuser_reecriture_historique`, hors portée `plateforme` : refuse toute suppression, toute
    modification sauf la pose unique de la fin d'une période en cours, **une insertion datée avant aujourd'hui** (DDD dont
    `effet_du`, période dont `debut` précède aujourd'hui) et **une fin posée avant aujourd'hui** ; déclencheur `BEFORE TRUNCATE`
    sur les deux tables ;
  - contraintes : `CHECK (fin > debut)`, index unique partiel `(locataire_id, antimicrobien_id) WHERE fin IS NULL` (une seule
    période en cours, même en concurrence) et `EXCLUDE USING gist (locataire_id WITH =, antimicrobien_id WITH =,
    daterange(debut, fin) WITH &&)` (aucun chevauchement), avec l'extension `btree_gist` (de confiance, livrée avec PostgreSQL 17
    et présente dans l'image Testcontainers `postgres:17` ; à vérifier sur l'offre gérée RDS, qui la propose) ;
  - **portée de cette protection** : la portée `plateforme` (variable de transaction `app.portee`) sert à l'amorçage des données
    d'exemple (`demo`, `volume`) et à la destruction d'un tenant par `locataire.detruire_tenant` (ADR 0017). Elle protège contre
    l'**accident** (requête manuelle, code fautif, rôle applicatif), **pas contre le propriétaire** de la base, qui peut poser
    cette portée ou désactiver un déclencheur ; ce dernier relève du contrôle des accès d'exploitation et de la journalisation
    de la base, non de l'application.
- **« Aujourd'hui »** : date du **fuseau de la plateforme** (`vinamedic.fuseau-horaire`, `America/Toronto`), celle de l'horloge
  injectée de l'application ; le déclencheur calcule la même date (`now() AT TIME ZONE 'America/Toronto'`). Il n'existe pas
  encore de fuseau par tenant ; s'il en vient un, l'application et le déclencheur devront le lire au même endroit.
- **Dates (codes distincts)** : DDD, entrée et sortie de surveillance au plus tôt aujourd'hui (400 `pharmacie.date-effet.passee`) ;
  entrée en surveillance avant la fin de la période précédente : 400 `pharmacie.surveillance.chevauchement` ; retrait non
  postérieur au début de la période en cours : 400 `pharmacie.surveillance.fin-avant-debut`.
- **Lectures sans agrégat** (CQRS, ADR 0003) : liste paginée, lecture unitaire et port publié `ReferentielAntimicrobiens` en SQL
  (`JdbcClient`), nombre constant de requêtes par page, état « à une date » calculé par la base.

## Conséquences
- (+) Aucune DDD ni période ne peut disparaître, changer ni être antidatée après coup, ni par le code, ni par une requête manuelle
  hors portée plateforme : les indicateurs passés sont reproductibles.
- (+) Deux écritures concurrentes : l'une passe, l'autre reçoit 409 nommant l'auteur — jamais de perte silencieuse
  (`ConcurrencePharmacieTest`, contrats) ; un seul traitement du conflit dans toute l'application (ADR 0040).
- (+) Aucune liste figée : voies et unités restent des données du tenant (ADR 0005).
- (−) Une DDD saisie par erreur ne se corrige pas : une révision datée d'une date ultérieure la remplace pour l'avenir.
- (−) **Une saisie future erronée n'est pas annulable avant sa prise d'effet** (par exemple une DDD datée du mois prochain, ou
  un retrait programmé) : ni l'application ni le rôle applicatif ne peuvent la supprimer. Story de reprise notée au
  [plan des stories](../stories/README.md) (annulation journalisée et motivée d'une saisie qui n'a pas encore pris effet).
- (−) La portée plateforme reste une porte : son usage est limité à l'amorçage et à la destruction d'un tenant, et doit le rester.
- (−) Libellés limités à fr-CA et en-CA (langues du produit) ; une troisième langue demandera un changeset.
- (−) Deux styles de persistance dans le module : JPA pour les insertions, SQL pour les écritures conditionnelles et les lectures
  (assumé par l'ADR 0009).

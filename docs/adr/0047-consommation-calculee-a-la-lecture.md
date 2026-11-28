# ADR 0047 — Consommation des antimicrobiens calculée à la lecture ; administrations non calculables comptées à part

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-07](../stories/VM-07.md) · **Précise :**
  [ADR 0003](0003-cqrs-sans-event-sourcing.md), [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md),
  [ADR 0042](0042-administrations-hl7-correspondances-et-quarantaine-rejouable.md)

## Contexte
EF-08 demande DDD, DOT et LOT pour 1 000 jours-présence par période, unité, molécule et classe ATC, **égaux au centième** à un
calcul fait à la main. Les sources appartiennent à trois modules : administrations et DDD datées (`pharmacie`), mouvements et
jours-présence (`parcours`), structure (`organisation`) ; aucun module ne lit les tables d'un autre (ADR 0001). Les DDD de l'OMS
sont révisées (une révision ne réécrit pas le passé, ADR 0041) ; une administration HL7 peut être remplacée ou annulée après coup
(ADR 0042) ; un mouvement ADT peut être annulé (ST-04). Volumétrie visée : de l'ordre de 60 000 doses par tenant et par an.

## Options
Calcul :
1. **Agrégats matérialisés quotidiens** (table `consommation.jour_unite_molecule` alimentée par les événements
   `AdministrationEnregistree` et les mouvements). Lecture rapide ; mais chaque correction tardive (remplacement, annulation,
   mouvement annulé, révision rétroactive d'une conversion) impose de recalculer des jours déjà agrégés, dans l'ordre et sans perte ;
   une seconde vérité à réconcilier ; DOT et LOT ne s'additionnent pas d'un jour à l'autre ni d'une unité à l'autre (couples
   distincts), il faudrait stocker les couples (usager, jour, molécule), c'est-à-dire presque la donnée source.
2. **Vue matérialisée PostgreSQL** rafraîchie la nuit. Écartée : franchit les schémas de trois modules (interdit), données de la
   veille seulement (« produits en temps réel », EF-05).
3. **Calcul à la lecture** : chaque port fournisseur rend ses lignes de la période par une requête indexée (types neutres) ; le
   domaine de `consommation` calcule en mémoire (ensembles de hachage), en décimal exact. Retenue.

Administrations dont la DDD ne se calcule pas (aucune DDD en vigueur pour la voie au jour, unité non convertible) :
(a) les ignorer — écartée : sous-estime en silence, contraire à EF-19 ; (b) refuser tout le calcul — écartée : une seule molécule
sans DDD (fosfomycine IV chez certains tenants) rendrait l'indicateur indisponible ; (c) **les exclure du seul numérateur DDD, les
compter dans DOT et LOT (qui n'ont pas besoin de DDD) et les signaler** par motif, nombre et molécules, ligne par ligne — retenue.
Une administration hors de tout séjour connu est exclue des trois indicateurs (population inconnue) et signalée de même.

## Décision
- Option 3 et option (c). Les indicateurs ne sont jamais stockés (MCD §5 : projections) ; la seule table du module est la table des
  **conversions d'unités**, donnée du tenant en ajout seul (aucune conversion codée, pas de transitivité).
- Bornes explicites : période ≤ 366 jours, ≤ 200 000 administrations et ≤ 200 000 présences par calcul, au-delà 422
  `consommation.volume.depasse` (jamais un résultat tronqué) ; index `pharmacie.administration (locataire_id, jour)`.
- Arrondi : une seule fois, au centième, `HALF_UP`, sur l'indicateur pour 1 000 jours-présence ; calcul intermédiaire en
  `BigDecimal` (10 décimales par division).
- Attribution d'une dose à l'unité du mouvement en cours à l'instant de l'administration ; jours-présence par unité au recensement de
  fin de journée (cohérent avec la convention de `PresenceSejours`).

## Conséquences
- **Positives :** toute correction (remplacement, annulation, mouvement annulé, DDD ou conversion ajoutée) est prise en compte au
  calcul suivant, sans reprise ; un seul calcul, pur et testé à 100 %, sert l'écran, `rapport` et `decision` ; résultats
  reproductibles (même période → même chiffre tant que les sources n'ont pas changé, et une DDD révisée ne change pas le passé).
- **Négatives :** coût proportionnel au volume de la période (≈ 60 000 lignes pour un mois du jeu `volume`) ; un rapport
  multi-annuel (VM-15) devra composer des périodes d'un an au plus ; trois lectures inter-modules par calcul. Si le plan `vm07`
  dépasse son SLO, un cache par (tenant, période close) ou des agrégats quotidiens **dérivés** (jamais vérité) seront réexaminés
  par un nouvel ADR.

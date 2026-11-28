# ADR 0048 — Dépistage par boîte d'envoi transactionnelle et passage quotidien ; clé usager × règle ; aucune rétroactivité

- **Statut :** Accepté (28 novembre 2026), **révisé** le 28 novembre 2026 après contre-revue (boîte d'envoi au lieu de
  l'évaluation `AFTER_COMMIT`) · **Sert :** EF-10, EF-11, EF-23, EF-29 (DV-2.9, 2.10, 2.22, 2.28) ; EF-19, EF-24 ·
  **Story :** [VM-10](../stories/VM-10.md)
- Numérotation : sans rapport avec l'« ADR 0048 (journalisation) » de la plateforme d'origine cité par les normes
  ([README](README.md), correspondance).

## Contexte
Le module `decision` évalue les règles de dépistage du tenant sur le contexte d'un usager (administrations, antibiogrammes) et
produit des alertes. La séquence S1 du dossier d'analyse place l'évaluation dans la transaction de réception de l'administration.
Quatre questions structurantes : **quand** évaluer (dans la transaction de l'événement, après sa validation, ou à part) ;
**combien de connexions** la réception HL7 tient (le pool est partagé par la réception, l'API et les tâches : ADR VM-04b) ;
comment garantir **l'idempotence** (un même événement rejoué, deux événements simultanés du même usager, plusieurs instances) ;
que faire d'une **nouvelle version** de règle vis-à-vis des données passées (rétroactivité). Certaines règles sont
**temporelles** (durée de traitement dépassée, report échu) : leur constat peut naître du seul passage du temps.

## Options
1. **Évaluation dans la transaction de l'événement** (`@EventListener`, lecture S1 littérale) : alerte cohérente avec la donnée,
   mais une erreur d'évaluation **annule la réception HL7** (quarantaine pour une raison étrangère au message) et la durée de la
   réception croît avec le nombre de règles.
2. **Évaluation synchrone après validation** (`@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW`, première version de
   cet ADR) — **écartée à la contre-revue** : la transaction propre prend une **seconde connexion** alors que la première n'est
   pas encore rendue (deux connexions par réception : sous charge, le pool s'épuise et les réceptions s'attendent l'une
   l'autre) ; l'accusé HL7 attend l'évaluation ; une évaluation en échec est perdue jusqu'au passage quotidien (aucune trace
   durable), et une panne entre la validation et l'évaluation perd le dépistage.
3. **Boîte d'envoi transactionnelle** : l'écouteur synchrone inscrit « usager à dépister » (`decision.usager_a_depister`) **dans
   la transaction de la réception** — même connexion, une écriture idempotente par usager ; un traitement planifié court consomme
   la boîte, **chaque usager dans sa transaction**, retire l'entrée au succès, garde et compte l'échec.
4. **Lot planifié seulement** : une alerte n'apparaît qu'au passage suivant (contraire au « temps réel », EF-20).
5. **File de messages externe** : robuste, mais une infrastructure de plus sans besoin de débit ; la boîte d'envoi en base donne
   la même garantie (inscrite si et seulement si la réception est validée) sans composant nouveau.

Idempotence de l'alerte : (a) index unique seul ; (b) `INSERT … ON CONFLICT` sur un index partiel (ne couvre pas la lecture de la
dernière clôture) ; (c) **verrou consultatif de transaction** sur la clé usager × règle, l'index unique partiel restant le second
rideau. Rétroactivité : (i) réévaluer l'historique à l'approbation d'une version ; (ii) **aucune**.

## Décision
- **Option 3 (boîte d'envoi) + passage quotidien.**
  - `DepistageEcouteur` (`@EventListener` synchrone) reçoit `AdministrationEnregistree` et `AntibiogrammeRecu` dans la
    transaction de la réception et appelle `InscrireUsagerGestionnaire` : suivi de l'usager (`decision.usager_suivi`, le jour le
    plus récent l'emporte) et inscription à la boîte (`INSERT … ON CONFLICT` sur la clé tenant × usager : une réinscription avance
    la **séquence**, rend l'usager dû et remet ses essais à zéro). Aucune évaluation, aucune seconde connexion : l'accusé HL7 part
    sans attendre le dépistage ; une réception annulée n'inscrit rien.
  - `ConsommationBoiteAdaptateur`, sur un **exécuteur dédié** (`ConfigurationPlanificationDecision`, deux fils `decision-`, hors
    du planificateur des autres modules), toutes les `vinamedic.decision.boite.intervalle` (5 s) : pour chaque tenant actif, une
    transaction courte **réserve** un lot (`boite.lot`, 100) d'usagers dus (`UPDATE … FROM (SELECT … FOR UPDATE SKIP LOCKED)`,
    réservation datée de `boite.reservation`, 2 min : plusieurs instances se partagent la boîte, une instance tombée libère ses
    réservations à expiration) ; puis **chaque usager est évalué dans sa transaction** (`EvaluerUsagerGestionnaire`) et retiré
    au succès — sauf s'il a été réinscrit pendant son dépistage (séquence changée) : il est alors libéré pour le lot suivant,
    aucune réception n'est perdue. Un échec est consigné sur l'entrée (essai compté, code d'erreur, nouvel essai à
    `boite.delai-reessai` × rang de l'essai), journalisé sans donnée ; au-delà de `boite.essais-maximum` (5) l'usager est
    **signalé** (journal ERROR, compteur) et n'est plus repris jusqu'à sa prochaine inscription (donnée nouvelle ou passage
    quotidien).
  - Mesures Micrometer : `vinamedic.decision.depistage.reussis`, `.echecs`, `.signales` (compteurs) et
    `vinamedic.decision.boite.profondeur` (jauge, profondeur au dernier passage).
  - **Passage quotidien** (`PassageQuotidienAdaptateur`, `vinamedic.decision.cron`, 00 h 15 par défaut, coupé par
    `vinamedic.decision.passage-actif: false`) : pour chaque tenant, une transaction courte inscrit à la boîte, **en deux
    écritures sans limite** (`INSERT … SELECT`), les usagers dont une alerte reportée est échue et les usagers suivis dont la
    dernière donnée date d'hier ou d'aujourd'hui. Aucune évaluation n'y est faite, aucun verrou n'y est tenu ; aucune troncature
    (plus de « 2 000 premiers usagers » ni de « 1 000 premiers reports »).
  - **Report échu** : il ne redevient « nouveau » (EF-11) que **si la règle se vérifie encore** — le réarmement n'a lieu qu'au
    constat (`Alerte.constater`) ; sans constat, l'alerte reste reportée (échue) et l'usager est réinscrit chaque jour.
  - La date d'évaluation est **toujours** celle de l'`Horloge`, jamais celle de la donnée reçue.
- **Fuseau — écart déclaré.** Le jour d'évaluation (`Horloge`) et le cron du passage quotidien sont au **fuseau de la
  plateforme** (`vinamedic.fuseau-horaire`, America/Toronto), le même pour tous les tenants ; un tenant d'un autre fuseau verrait
  son passage décalé. Acceptable pour l'appel d'offres visé (Québec, un seul fuseau) ; un fuseau par tenant demandera un passage
  par tenant à son heure (nouvel ADR).
- **Idempotence (c)** : `pg_advisory_xact_lock` sur la clé (tenant, usager, règle) avant de lire l'alerte ouverte et la dernière
  clôture ; arbitrage dans le domaine (`ArbitrageAlertes`) ; index unique partiel « une alerte ouverte par clé ». Le **constat**
  (motif, version de règle, priorité, instant) et l'**état** (action d'une personne, sur la version lue, ADR 0040) s'écrivent par
  deux écritures distinctes : un constat n'avance pas la révision et ne fait donc pas échouer l'action d'une personne, et une
  action n'efface pas un constat enregistré depuis sa lecture.
- **Aucune rétroactivité (ii)** : la version en vigueur est celle du jour de l'évaluation ; une version n'est approuvable que si
  sa date d'effet n'est pas passée (ADR 0041).
- **Périmètre (EF-24)** : le contexte ne retient que les molécules sous surveillance au jour de l'évaluation.

## Conséquences
- La réception HL7 (VM-04, VM-05) tient **une** connexion et ne peut pas échouer à cause d'une règle ; son coût propre est deux
  écritures indexées (suivi, boîte). Une alerte apparaît au plus un intervalle de boîte (5 s) après l'accusé ; les essais
  déclenchent la consommation eux-mêmes.
- Le pool (20 connexions, ADR VM-04b et SLO §4.2) n'est jamais tenu deux fois par une réception ; la consommation n'occupe qu'une
  connexion à la fois (fils dédiés, un usager par transaction).
- Un dépistage en échec n'est jamais perdu : il reste dans la boîte, compté, jusqu'au succès ou au signalement.
- Le contexte est **borné** (90 jours, 20 pages d'administrations, 1 000 antibiogrammes).
- Le verrou consultatif ne sérialise que les évaluations d'un même usager × règle : aucun verrou global.
- Ajouter une stratégie = une classe `Politique…`, une constante de `TypeCritere` et son enregistrement au registre (OCP) ; une
  stratégie qui lit une autre source (créatinine, mouvements) inscrira l'usager de la même façon.
- Les alertes ne sont pas résolues automatiquement quand le constat disparaît (choix prudent : le pharmacien décide).

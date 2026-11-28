# ADR 0048 — Dépistage évalué après validation de l'événement et par un passage quotidien ; clé usager × règle ; aucune rétroactivité

- **Statut :** Accepté (28 novembre 2026) · **Sert :** EF-10, EF-11, EF-23, EF-29 (DV-2.9, 2.10, 2.22, 2.28) ; EF-19, EF-24 ·
  **Story :** [VM-10](../stories/VM-10.md)
- Numérotation : sans rapport avec l'« ADR 0048 (journalisation) » de la plateforme d'origine cité par les normes
  ([README](README.md), correspondance).

## Contexte
Le module `decision` évalue les règles de dépistage du tenant sur le contexte d'un usager (administrations, antibiogrammes) et
produit des alertes. La séquence S1 du dossier d'analyse place l'évaluation dans la transaction de réception de l'administration.
Trois questions structurantes : **quand** évaluer (synchrone dans la transaction de l'événement, après sa validation, ou
seulement par lot planifié) ; comment garantir **l'idempotence** (un même événement rejoué, deux événements simultanés du même
usager) ; que faire d'une **nouvelle version** de règle vis-à-vis des données et alertes passées (rétroactivité). Certaines
règles sont **temporelles** (durée de traitement dépassée, report échu) : leur constat peut naître du seul passage du temps.

## Options
1. **Évaluation dans la transaction de l'événement** (`@EventListener`, lecture S1 littérale) : alerte cohérente avec la donnée,
   mais une erreur d'évaluation (règle mal paramétrée, base indisponible) **annule la réception HL7** : le message part en
   quarantaine pour une raison étrangère à son contenu ; la durée de la réception croît avec le nombre de règles.
2. **Évaluation après validation** (`@TransactionalEventListener(AFTER_COMMIT, fallbackExecution)`), dans une **transaction
   propre**, dans le même fil : la réception ne dépend jamais du dépistage ; une réception annulée n'évalue rien ; l'alerte existe
   quand l'accusé de réception part (essais déterministes). Une évaluation en échec est rattrapée par le passage quotidien.
3. **Lot planifié seulement** : simple, mais une alerte n'apparaît qu'au passage suivant (contraire à « temps réel », EF-20).
4. **File de messages** (boîte d'envoi, consommateur asynchrone) : robuste, mais une infrastructure de plus sans besoin de débit.

Idempotence : (a) index unique seul (l'insertion concurrente échoue et annule la transaction) ; (b) `INSERT … ON CONFLICT` sur
un index partiel (ne couvre pas la lecture de la dernière clôture pour le délai de réarmement) ; (c) **verrou consultatif de
transaction** sur la clé usager × règle, puis lecture et écriture, l'index unique partiel restant le second rideau.

Rétroactivité : (i) réévaluer tout l'historique à l'approbation d'une version ; (ii) **aucune** : une version s'applique aux
évaluations faites à partir de sa date d'effet.

## Décision
- **Option 2 + passage quotidien.** `DepistageEcouteur` écoute `AdministrationEnregistree` et `AntibiogrammeRecu` après
  validation et lance `EvaluerUsagerGestionnaire` en `REQUIRES_NEW` ; toute erreur est journalisée (catégorie, sans donnée) et ne
  remonte pas. Le passage quotidien (`ConfigurationPlanificationDecision`, cadence `vinamedic.decision.intervalle`, coupé par
  `vinamedic.decision.passage-actif: false`) sert, tenant par tenant et chacun dans sa transaction : réarmement des reports échus,
  puis réévaluation des **usagers suivis** (table `decision.usager_suivi`, alimentée par les écouteurs) dont la dernière donnée
  date d'hier ou d'aujourd'hui. La date d'évaluation est **toujours** celle de l'`Horloge` (jour du tenant), jamais celle de la
  donnée reçue.
- **Idempotence (c)** : `pg_advisory_xact_lock` sur la clé (tenant, usager, règle) avant de lire l'alerte ouverte et la dernière
  clôture ; arbitrage dans le domaine (`ArbitrageAlertes` : créer, actualiser, réarmer, ignorer) ; index unique partiel « une
  alerte ouverte par clé ». Évaluer deux fois le même contexte ne change rien d'autre que l'instant du dernier constat.
- **Aucune rétroactivité (ii)** : la version en vigueur est celle du jour de l'évaluation ; une alerte déjà émise garde la
  version qui l'a émise (actualisée au constat suivant) ; une version n'est approuvable que si sa date d'effet n'est pas passée
  (ADR 0041 : dates d'effet non rétroactives).
- **Périmètre (EF-24)** : le contexte ne retient que les molécules sous surveillance au jour de l'évaluation ; une molécule
  retirée cesse donc d'alerter, quelle que soit la stratégie.

## Conséquences
- La réception HL7 (VM-04, VM-05) est inchangée et ne peut pas échouer à cause d'une règle ; une alerte peut manquer jusqu'au
  passage suivant si l'évaluation échoue (journalisé, rattrapé).
- Le contexte est **borné** (90 jours, 2 000 administrations, 1 000 antibiogrammes) ; les stratégies ne peuvent pas demander une
  fenêtre plus longue (bornes des paramètres).
- Le verrou consultatif sérialise les évaluations d'un même usager × règle seulement : aucun verrou global.
- Ajouter une stratégie = une classe `Politique…`, une constante de `TypeCritere` et son enregistrement au registre (OCP) ; une
  stratégie qui lit une autre source (créatinine, mouvements) branchera son événement de la même façon.
- Les alertes ne sont pas résolues automatiquement quand le constat disparaît (choix prudent : le pharmacien décide).

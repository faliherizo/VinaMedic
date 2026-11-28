# ADR 0049 — Ligne du temps de l'usager : composée à la lecture par les ports publiés, mesures suivies au laboratoire

- **Statut :** Accepté · **Date :** 2026-11-28 · **Story :** [VM-08](../stories/VM-08.md) · **Précise :**
  [ADR 0003](0003-cqrs-sans-event-sourcing.md), [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0043](0043-antibiogrammes-module-microbiologie-versions-en-ajout-seul.md)

## Contexte
EF-12 (DV-2.11) exige qu'antibiotiques (début, fin), cultures préliminaires et finales, FSC, CRP, créatinine et dosages
apparaissent sur un même axe, au jour près, et ENF-24 qu'elle s'affiche en moins d'une seconde. Ces faits appartiennent à quatre
modules (`pharmacie`, `laboratoire`, `microbiologie`, `parcours`) ; le module `suivi` les présente. Deux questions : où vit la
ligne du temps, et d'où viennent les analyses de biochimie et d'hématologie, que `laboratoire` ne conservait pas (il ne gardait
d'un ORU que le spécimen et les organismes).

## Options
Composition :
1. **Projection matérialisée** dans `suivi` (tables alimentées par les événements `AdministrationEnregistree`, `ResultatRecu`,
   `AntibiogrammeRecu`). Écartée : copie de renseignements de santé dans un quatrième schéma (surface d'exposition, rétention et
   destruction à doubler, ENF-21), cohérence à terme à prouver (rejeu, corrections RXA-21, versions corrigées), et les événements
   ne portent pas tout (libellés, versions antérieures). Le volume d'un usager sur 92 jours ne la justifie pas.
2. **Composition à la lecture** : un gestionnaire de requête de `suivi` lit les ports publiés (types neutres, bornés) des modules
   propriétaires et compose la vue. Retenue : aucune donnée copiée, toujours à jour (une correction de la pharmacie ou une version
   corrigée du laboratoire apparaît à la lecture suivante), conforme à l'isolation des modules (`application.port` /
   `application.vue` seulement). Le coût est borné par la fenêtre (≤ 92 jours) et par une limite par lecture.
3. Composition dans le client (quatre appels REST). Écartée : quatre permissions à accorder, la règle de continuité et le jour
   civil codés côté client, la consultation impossible à consigner une seule fois avant la divulgation (EF-34).

Analyses suivies :
(a) table de codes propre à `suivi` — écartée : `suivi` ne reçoit aucun message ; les mesures seraient perdues à la réception ;
(b) liste figée de codes LOINC — écartée (ADR 0005 ; les SIL du CISSS emploient des codes locaux, Q-04) ;
(c) **catalogue du référentiel désigné pour le rôle `laboratoire.analyses-suivies`** et ses correspondances datées ; le laboratoire
retient, à la réception, la valeur numérique des OBX traduites, dans la version du résultat — retenue : même mécanisme que
`microbiologie.antibiotiques` (ADR 0043), mêmes écrans, journal de configuration et historique ; les mesures suivent le cycle des
versions du résultat (préliminaire, final, corrigé).

## Décision
- Module `suivi` **sans table** : `ConsulterLigneTempsGestionnaire` compose `SejoursPatient` (parcours, nouveau),
  `AdministrationsPatient#parJour` et `ReferentielAntimicrobiens` (pharmacie), `ResultatsPatient` (laboratoire, nouveau),
  `HistoriqueAntibiogrammes` (microbiologie) et les libellés du référentiel. Permission `suivi.ligne-temps.lire` ;
  **aucune dépendance d'activation** (ADR 0019) : désactiver le laboratoire ou la microbiologie (inactive par défaut) reste possible
  sans éteindre la ligne du temps, dont la famille correspondante est alors tue (voir « Modules désactivés »).
- **Continuité d'un antibiotique** : règle du domaine (`ContinuiteAdministrations`) par molécule × voie, écart toléré propriété de
  la plateforme (`vinamedic.suivi.ligne-temps.jours-sans-administration-toleres`, 0 à 3, défaut 1).
- **Jour civil** dans le fuseau de la plateforme (`vinamedic.fuseau-horaire`, `America/Toronto`) pour un instant ; date de
  l'horodatage local pour une donnée HL7 sans fuseau.
- **Mesures suivies** : colonne `mesures` (JSONB, ≤ 100 éléments) de `laboratoire.version_resultat` ; `ResultatRecuVue.Observation`
  porte l'unité (OBX-6.1) ; sans désignation, rien n'est retenu et aucune quarantaine n'est levée.
- **Culture classée positivement** (révision après revue) : la première version classait « culture » tout résultat sans mesure, ce
  qui montrait chaque OBR enfant d'antibiogramme Softmic comme une seconde culture « préliminaire, aucun organisme », ainsi que toute
  biochimie non suivie. Désormais : (a) le tenant désigne ses analyses de culture (catalogue au rôle `laboratoire.analyses-culture`,
  correspondances datées du code OBR-4.1), traduit et retenu **à la réception** (`version_resultat.est_culture`) ; (b) un OBR enfant
  garde l'identifiant chez la source de son résultat parent (`identifiant_parent`, OBR-29) et n'est **jamais** une culture à part
  entière ; (c) un résultat ni culture ni porteur de mesure suivie n'apparaît pas. Les résultats reçus avant la désignation ne sont
  pas reclassés (aucun contenu de message conservé, ENF-21).
- **Fenêtre des cultures** : une culture apparaît si elle a été prélevée dans la fenêtre **ou** si une de ses versions y a été reçue
  (culture prélevée la veille dont le résultat final arrive dans la fenêtre) ; ses isolats sont lus depuis son prélèvement.
- **Modules désactivés** (ADR 0019) : la ligne du temps ne lit pas la famille d'un module désactivé pour le tenant (parcours,
  pharmacie, laboratoire ; microbiologie pour les isolats) ; elle n'expose donc jamais, par sa propre permission, les données d'un
  module que l'opérateur a éteint.
- **Consignation avant divulgation** : événement synchrone `LigneTempsConsultee` → `audit` (nature `LIGNE_TEMPS`), publié après la
  vérification de l'usager et avant toute lecture clinique.
- Fenêtre plutôt que pagination ; dépassement d'une borne → `suivi.ligne-temps.trop-volumineuse` (422), jamais une liste tronquée ;
  exception à la pagination obligatoire déclarée par `@LectureComposeeBornee` ([ADR 0050](0050-lecture-composee-bornee.md)).

## Conséquences
- Positives : aucune donnée de santé copiée ; une correction à la source se voit immédiatement ; la ligne du temps et VM-09 (listes
  de travail) partagent le module sans schéma à migrer ; la règle de continuité est testée à 100 % dans le domaine.
- Négatives : sept lectures par consultation (mesurées par le plan `vm08`) ; si ENF-24 n'est pas tenue au tir, une projection
  matérialisée par usager redeviendra l'option 1 (nouvel ADR). Les mesures reçues avant la désignation du catalogue ne sont pas
  reprises (aucun contenu de message conservé, ENF-21). Un résultat dont aucune analyse n'est suivie est présenté comme une culture
  (règle documentée dans la fiche VM-08, §3).
- À faire : écart toléré paramétrable par le tenant si un établissement le demande ; résultats qualitatifs.

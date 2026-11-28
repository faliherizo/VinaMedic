# ADR 0046 — Antibiogramme cumulé calculé à la lecture, paramètres du tenant en ajout seul

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-14](../stories/VM-14.md) · **Précise :**
  [ADR 0003](0003-cqrs-sans-event-sourcing.md), [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md), [ADR 0043](0043-antibiogrammes-module-microbiologie-versions-en-ajout-seul.md)

## Contexte
EF-18 (DV-2.17) exige des antibiogrammes cumulés « modulables et exportables par période » : premier isolat par usager et
période (CLSI M39), seuil minimal d'isolats configurable, export. « Modulables » veut dire un périmètre choisi à chaque demande
(période, installation, unité, type de spécimen, organisme, antibiotique ou classe ATC, EF-04). Les antibiogrammes de VM-05 sont
versionnés en ajout seul ; une correction reçue après coup change l'antibiogramme cumulé d'une période déjà close. Le volume visé
reste modeste (≈ 15 000 cultures positives par an pour le CISSS, ≈ 20 molécules par isolat).

## Options
Calcul :
1. **Matérialisé** (table de comptes par jour × organisme × molécule, alimentée à la réception). Écartée : le premier isolat
   dépend du **périmètre filtré** (un antibiogramme des urines retient le premier isolat urinaire), de la période et des
   spécimens de dépistage du tenant ; aucune table de comptes ne se recombine pour donner le premier isolat d'un autre
   périmètre. Il faudrait matérialiser les isolats eux-mêmes, ce que les tables de VM-05 sont déjà, et recalculer à chaque
   correction ou changement de paramètre (risque d'écart silencieux).
2. **Vue matérialisée rafraîchie** (PostgreSQL). Écartée : mêmes limites que (1) pour le périmètre ; rafraîchissement global
   incompatible avec la RLS par tenant et l'ajout continu.
3. **Calcul à la lecture en une requête agrégée** (CQRS, port `AntibiogrammeCumuleLecture`) : versions courantes définitives du
   périmètre, premier isolat par `DISTINCT ON (patient, organisme)`, interprétation la moins sensible par molécule, comptes.
   Retenue : toujours juste (version courante, corrections et retraits pris en compte), aucun état à resynchroniser ; seuls des
   compteurs remontent ; plan indexé (`version_antibiogramme_preleve_ix`) mesuré au tir `vm14`.

Règles M39 : (a) en SQL seulement — écartée (la règle ne serait prouvée que par l'intégration) ; (b) **dans le domaine
(`ReglesCumul`) et en SQL, prouvés égaux par un contrat partagé** (doublure qui applique le domaine, adaptateur SQL, jeu de
référence calculé à la main) — retenue.

Paramètres (seuil, spécimens de dépistage) : (a) configuration applicative — écartée (ADR 0005 : donnée du tenant) ; (b) agrégat
modifiable à verrou optimiste (comme les paramètres de la pharmacie) — écartée : un antibiogramme publié doit pouvoir dire sous quel
seuil il a été produit ; (c) **versions en ajout seul** (`microbiologie.parametres_cumul`, numéro = ETag, `If-Match` exigé, 409
nommant l'auteur) — retenue ; la réponse du calcul porte la version appliquée.

Unité : (a) unité reçue avec la culture — écartée pour VM-14 (VM-05 ne lit pas PV1-3 ; changer la réception est hors périmètre) ;
(b) **unité où se trouvait l'usager au prélèvement, d'après les mouvements effectifs du parcours**, lue par un nouveau port publié
`parcours.PresencesUnites` (intervalles bornés, au plus 20 000, sinon 422) puis appliquée dans la même requête — retenue.

## Décision
Calcul à la lecture (option 3), règles au domaine et en SQL sous contrat partagé, paramètres en ajout seul, unité par les
présences du parcours. Export CSV et XLSX par Apache POI (déjà employé par MT-10 c), filtre automatique sur l'en-tête ; PDF
reporté à VM-15 (aucun générateur PDF en usage dans le code).

## Conséquences
- Une correction reçue ou un changement de seuil se reflète au calcul suivant ; un export daté porte la version des paramètres.
- Coût par demande proportionnel aux versions de la période ; borne : 5 ans, 50 valeurs par filtre, 20 000 présences d'unité.
  Si le tir `vm14` dépasse le SLO T1 (2 s) sur une année, l'option (1) revient sous forme de table d'isolats « premiers » par
  tenant et période civile, recalculée par événement — nouvel ADR.
- Le domaine porte M39 sans base de données (100 % couvert) ; la doublure des essais applique exactement ces règles.
- `parcours` publie un port de plus ; `organisation.RepertoireInstallations` liste installations et unités (choix des filtres).

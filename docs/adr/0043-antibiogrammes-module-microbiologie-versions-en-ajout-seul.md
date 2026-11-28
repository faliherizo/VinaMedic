# ADR 0043 — Antibiogrammes : module `microbiologie`, frontière avec `laboratoire`, versions en ajout seul

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-05](../stories/VM-05.md) · **Précise :**
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md), [ADR 0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md),
  [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md) · **Hors champ :**
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (aucune écriture par l'interface)

## Contexte
Softmic transmet les cultures et leurs antibiogrammes en ORU^R01 : OBX d'organisme (isolat numéroté en OBX-4) et OBX de
sensibilité (antibiotique en OBX-3, CMI ou diamètre en OBX-5, interprétation S/I/R en OBX-8, méthode en OBX-17), dans le groupe
OBR de la culture ou dans un OBR enfant (OBR-26/OBR-29). Le module `laboratoire` (socle PCI) reçoit déjà le résultat : spécimen,
organismes, versions préliminaire / final / corrigé. Les antibiogrammes cumulés (VM-14, CLSI M39), la ligne du temps (VM-08) et
les règles de désescalade (VM-10) ont besoin des sensibilités, par antimicrobien **du référentiel** (VM-01), à chaque version.

## Options
Frontière :
1. **Étendre `laboratoire`** (sensibilités dans `version_resultat`). Écartée : `laboratoire` est générique (hématologie,
   biochimie), sans connaissance des antimicrobiens ; il devrait dépendre de `pharmacie` et porter les invariants et le port de
   l'antibiogramme cumulé.
2. **Module `microbiologie`** (§3 de l'architecture de la solution), alimenté par `integration` après le laboratoire, dans la même
   unité de travail, qui rattache l'antibiogramme au résultat par son origine (système source, OBR-3.1) via un port publié du
   laboratoire. Retenue.
3. Abonnement de `microbiologie` à `ResultatRecu`. Écartée : l'événement ne porte (à raison) aucun code source ni contenu de
   message ; il faudrait l'enrichir des OBX, contraire à la règle des types neutres.

Correspondance antibiotique Softmic → antimicrobien :
(a) table de correspondances propre à `microbiologie` — écartée (second mécanisme de correspondance, second écran) ;
(b) **catalogue du `referentiel` désigné pour le rôle `microbiologie.antibiotiques`**, dont chaque valeur porte le code de
l'antimicrobien, et ses **correspondances datées** (MT-04) — retenue : réutilise l'écran, l'historique et le journal de
configuration existants ; la valeur est vérifiée contre le référentiel VM-01 à chaque réception (`microbiologie.antimicrobien.inconnu`).

Versions :
(i) réécriture de l'antibiogramme à chaque message — écartée (perte du préliminaire, indicateurs non reproductibles) ;
(ii) **entités en ajout seul** : un antibiogramme par (résultat, isolat), une version par réception qui change le contenu,
lignes numérotées par rang — retenue ; un renvoi au contenu identique n'ajoute rien (idempotence de contenu, en plus de MSH-10).

Interprétation : catalogue du tenant ou énumération ? S, I et R sont les catégories **de la norme** (HL7 0078, CLSI), non une
donnée de l'organisme : **énumération `Interpretation`**, toute autre valeur en quarantaine ; élargir (SDD, NS) passera par un ADR.

## Décision
- Module `microbiologie` (paquets imposés), agrégat `Antibiogramme` ; `integration` remet chaque groupe OBR au port
  `ReceptionAntibiogrammes` après `ReceptionResultats` ; `laboratoire` publie `codesObservationOrganisme` et
  `HistoriqueResultats.parOrigine`.
- Tables `microbiologie.antibiogramme`, `version_antibiogramme`, `sensibilite` : RLS forcée, rôle applicatif `SELECT, INSERT`,
  déclencheurs refusant `UPDATE`, `DELETE`, `TRUNCATE` hors portée plateforme ; aucune clé étrangère vers un autre module.
- Quarantaine à motif nommé (code stable) pour chaque code non traduit ; message entier annulé (ADR 0012) ; rejeu = renvoi du même
  message après correction (un message en exception n'est pas définitif).
- Port publié `HistoriqueAntibiogrammes` (version courante, types neutres, borné) et événement `AntibiogrammeRecu`.
- `microbiologie` n'est **pas** déclaré dépendant de `laboratoire` dans `vinamedic.modules.dependances` : la dépendance est un
  flux de données, et la déclarer interdirait de désactiver le laboratoire seul (comportement existant de la console) ; sans
  laboratoire, aucun résultat n'est reçu, donc aucun antibiogramme.
- **Module `microbiologie` désactivé pour un tenant** (ADR 0019) : `RecevoirAntibiogrammesGestionnaire` consulte
  `ModulesInactifs` et ignore les OBX ; les cultures sont reçues par le laboratoire exactement comme avant VM-05. Module actif
  mais catalogue des antibiotiques non désigné : quarantaine `microbiologie.parametres.incomplets`, rejouable — option écartée :
  ignorer en silence, qui perdrait des antibiogrammes sans trace pour un tenant qui a souscrit au module.

## Conséquences
- **Positives :** aucun code Softmic dans le logiciel ; versions reproductibles pour l'antibiogramme cumulé ; un seul mécanisme
  de correspondance ; `laboratoire` reste générique.
- **Négatives :** la désignation du catalogue des antibiotiques et ses valeurs (une par antimicrobien) se font par les écrans
  génériques du référentiel (écran dédié : story ultérieure) ; le contrat HL7 (OBX-4 non vide et OBX-8 non vide pour une
  sensibilité, OBR-29 pour un OBR enfant) est à confirmer avec l'établissement (Q-04) ; une sensibilité mal rattachée met tout le
  message en quarantaine.

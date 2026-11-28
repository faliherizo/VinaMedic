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
donnée de l'organisme : **énumération `Interpretation`** ; une OBX dont OBX-8 sort de S, I, R n'est pas une sensibilité ; élargir (SDD, NS) passera par un ADR.

## Décision
- Module `microbiologie` (paquets imposés), agrégat `Antibiogramme` ; `integration` remet chaque groupe OBR au port
  `ReceptionAntibiogrammes` après `ReceptionResultats` ; `laboratoire` publie `codesObservationOrganisme` et
  `HistoriqueResultats.parOrigine`.
- Tables `microbiologie.antibiogramme`, `version_antibiogramme`, `sensibilite` : RLS forcée, rôle applicatif `SELECT, INSERT`,
  déclencheurs refusant `UPDATE`, `DELETE`, `TRUNCATE` hors portée plateforme ; aucune clé étrangère vers un autre module.
- Quarantaine à motif nommé (code stable) pour chaque code non traduit ; message entier annulé (ADR 0012) ; rejeu = renvoi du même
  message après correction (un message en exception n'est pas définitif).
- Port publié `HistoriqueAntibiogrammes` (version courante, types neutres, borné) et événement `AntibiogrammeRecu`.
- **Dépendances (ADR 0019)** : `microbiologie: [laboratoire, pharmacie]` dans `vinamedic.modules.dependances`. Désactiver un module
  ne retire que ses permissions : `integration` continuerait d'appeler la microbiologie d'un tenant sans laboratoire. Le
  laboratoire ne se désactive donc plus seul tant que la microbiologie est active (comportement voulu des dépendances).
- **Inactive par défaut** : le changeset `locataire:009-vm05-microbiologie-inactive-par-defaut` ajoute `microbiologie` aux
  `modules_inactifs` de chaque tenant existant et pose la valeur par défaut de la colonne à `{microbiologie}` : un tenant créé
  ensuite par la console naît sans elle, l'opérateur l'active (MT-10 a) quand le paramétrage est prêt. Tenants fictifs de
  démonstration et de mesure : activée par `locataire demo-002` et `volume-002`.
- **Module désactivé** : `RecevoirAntibiogrammesGestionnaire` consulte `ModulesInactifs` et ignore les OBX ; la culture est reçue par
  le laboratoire exactement comme avant VM-05 (ACK AA, essai de non-régression ST-01 bis). **Module actif sans catalogue des
  antibiotiques désigné** : quarantaine `microbiologie.parametres.incomplets`, rejouable — ignorer en silence perdrait des
  antibiogrammes sans trace pour un tenant qui a activé le module.
- **Reconnaissance d'une sensibilité** : OBX hors codes d'organisme dont OBX-8 vaut `S`, `I` ou `R` (catégories de la table HL7
  0078 propres à l'antibiogramme). Option écartée : reconnaître par le catalogue des antibiotiques (OBX-3 présent dans ses
  correspondances) — une lecture de plus par OBX de chaque message, et un antibiotique sans correspondance serait ignoré au lieu
  d'être mis en quarantaine. Les indicateurs A, N, H, L… (hématologie, biochimie) ne déclenchent rien ; SDD et NS ne sont pas lus
  (Q-04 : à ajouter par ADR si l'établissement les transmet). Une sensibilité qu'aucun isolat ne porte est mise en quarantaine
  (`microbiologie.isolat.organisme-inconnu`), jamais acquittée en silence.
- **OBR enfant** (OBR-29) : il reste un groupe à part entière pour le laboratoire (son résultat est créé comme avant VM-05, et un
  parent absent du message est accepté comme avant) ; la microbiologie rattache ses sensibilités à l'isolat du parent (OBR-26.2,
  organisme OBR-26.3) et au résultat parent (OBR-29), avec **le statut de l'enfant** (OBR-25).
- **Isolat retiré** : un groupe définitif (F ou C) fait foi des isolats de la culture ; un isolat qu'il ne déclare plus reçoit une
  version `RETIRE`, sans ligne, que le port publié exclut des isolats testés (VM-14).
- **Une ligne par couple (antimicrobien, méthode)** dans une version (index unique en base) ; un doublon met le message en
  quarantaine (`microbiologie.sensibilite.en-double`). Le renvoi d'un contenu identique, à l'ordre des lignes près, n'ajoute rien.
- **Port publié** : au-delà de la limite (≤ 10 000), erreur explicite `microbiologie.historique.limite-depassee`, jamais une liste
  tronquée. **Fiche de l'usager** : paginée par culture, une culture n'est jamais coupée entre deux pages.
- **Analyse ORU** : la borne de ST-01 bis (100 observations à valeur par groupe) est inchangée ; les observations retenues pour leur
  seule interprétation portent le total à 200 au plus, la taille maximale d'un antibiogramme.

## Conséquences
- **Positives :** aucun code Softmic dans le logiciel ; versions reproductibles pour l'antibiogramme cumulé ; un seul mécanisme
  de correspondance ; `laboratoire` reste générique.
- **Négatives :** la désignation du catalogue des antibiotiques et ses valeurs (une par antimicrobien) se font par les écrans
  génériques du référentiel (écran dédié : story ultérieure) ; le contrat HL7 (OBX-4 et OBX-8 ∈ {S, I, R} pour une sensibilité,
  OBR-26/OBR-29 pour un OBR enfant) est à confirmer avec l'établissement (Q-04) ; une sensibilité mal rattachée met tout le
  message en quarantaine ; l'opérateur doit activer la microbiologie de chaque tenant.

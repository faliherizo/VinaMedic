# ADR 0042 — Administrations HL7 : correspondances par le référentiel, corrections ajoutées, quarantaine chiffrée rejouable

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-04](../stories/VM-04.md) · **Précise :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md), [ADR 0013](0013-journal-de-configuration-par-interception.md),
  [ADR 0015](0015-purge-par-fonction-de-base-a-liste-blanche.md), [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md)
- **Écart déclaré** à la règle de ST-01 « la trace d'un message ne contient jamais son contenu » : voir « Décision », point 4. Références
  du dossier : ENF-07 (intégrité, MSH-10), ENF-08 (chiffrement au repos), ENF-14 (file d'entrée persistante et rejouable), ENF-21
  (journalisation et rétention), `10_securite.md` (« message reçu, rejeté, rejoué » : 1 an).

## Contexte
VM-04 reçoit les administrations d'antibiotiques de GespharX (RAS^O17 v2.5.1) et doit : traduire les codes de la source sans rien
coder (EF-22), retrouver chaque dose au jour près, sans double compte, dans les calculs (EF-25), acquitter, mettre en quarantaine
un message dont un code est inconnu **ou dont un segment obligatoire manque**, et le **rejouer** après correction depuis l'écran
d'administration (EF-21, `09_integrations_hl7.md` §2). Questions structurantes : où vit la correspondance « code GespharX →
antimicrobien » ; comment s'inscrivent les corrections RXA-21 dans un historique de faits ; comment garantir l'unicité d'une dose
quand le MLLP traite chaque connexion dans son propre fil et qu'une source renvoie un message non acquitté ; comment rejouer un
message dont la trace ne garde pas le contenu, et comment journaliser ce rejeu.

## Options
**Correspondance du médicament**
1. Table propre à la pharmacie — écartée : reproduit le `referentiel` (datation, remplacement, unicité, journal, écran MT-04).
2. Code GespharX en attribut de l'antimicrobien — écartée : ni daté, ni multiple, ni propre à un système source.
3. **Correspondances du `referentiel`** vers un catalogue désigné pour le rôle `pharmacie.medicament` — retenue.

**Unicité d'une dose**
- (a) vérifier puis insérer dans l'application — écartée : deux réceptions simultanées passent toutes deux la vérification ;
  (b) **trace MSH-10 réservée en tête de l'unité de travail** (`INSERT … ON CONFLICT DO NOTHING` puis `SELECT … FOR UPDATE`,
  séquence S1) **et index unique partiel** sur les ajouts — retenue.

**Corrections de la source** — (a) mise à jour ou suppression — écartée (faits, indicateurs reproductibles) ; (b) **nouvelle ligne
qui clôt** — retenue.

**Rejeu et journal** — contenu en clair dans la trace : écarté ; **contenu chiffré à part, le temps de la quarantaine** : retenu.
Journal par interception (`@ModificationConfiguration`) : écarté, son entrée était validée après l'effet du rejeu (deux transactions,
contraire à l'ADR 0013) ; **événement publié dans la transaction de l'effet** : retenu.

## Décision
1. **Aucun code de GespharX dans le logiciel.** Médicament (RXA-5.1) par la correspondance en vigueur du catalogue désigné
   `pharmacie.medicament` puis l'antimicrobien de ce code ; voie (RXR-1.1) et unité (RXA-7.1) par les catalogues désignés dans
   `ParametresPharmacie`. Sans correspondance : refus à code stable, jamais de valeur par défaut.
2. **Clé d'une administration chez la source : connecteur récepteur + ORC-3.1 + RXA-2.** Le connecteur (un par site) sépare deux
   sites aux numéros d'ordre qui se recouvrent ; ORC-3.1 (ordre exécuté par la pharmacie) est seul retenu, ORC-2.1 (ordonnance) ne
   le remplace jamais : son absence met le message en quarantaine. Un connecteur dont la source numérote autrement relèvera d'un
   paramètre de connecteur, non requis par GespharX.
3. **Historique en ajout seul, unicité en base.** `pharmacie.administration` : `SELECT, INSERT` seulement, déclencheur qui refuse
   `UPDATE`, `DELETE`, `TRUNCATE` hors portée plateforme. Une correction (`U`) ajoute un `REMPLACEMENT`, une annulation (`D`, ou
   `U` d'une dose non donnée) une `ANNULATION`, chacune **clôt** la ligne en vigueur (`cloture_id` unique). Index unique partiel
   `administration_ajout_uk (locataire_id, connecteur, identifiant_source) WHERE action = 'AJOUT'` : un seul ajout par administration,
   même sous deux messages simultanés (le second est mis en quarantaine `reception-concurrente`, rejouable). Un nouvel ajout d'une
   administration **déjà reçue puis annulée** est refusé (`pharmacie.administration.deja-annulee`) : jamais de « résurrection » sous
   le même identifiant ; la source doit émettre un nouvel identifiant. Plus d'une ligne en vigueur → `historique-incoherent`, jamais
   une erreur 500.
4. **Idempotence MSH-10 dans l'unité de travail.** La trace est réservée (statut `RECU`, jamais validé sous cet état) en tête de la
   même transaction que l'application et l'issue ; un second dépôt du même MSH-10 attend la fin du premier puis devient un doublon
   (ACK AA). Un refus métier annule cette transaction ; la mise en exception suit dans une seconde, qui réserve de nouveau et ne
   remplace jamais une trace devenue définitive entre-temps.
5. **Quarantaine chiffrée et purgée.** Contenu d'un message en exception dans `integration.quarantaine`, chiffré AES-256-GCM (clé
   dérivée par HKDF de la clé maîtresse partagée `vinamedic.chiffrement`, pour le tenant et l'usage « quarantaine » ; tenant et
   message en données authentifiées ; préfixe de version `v1:` pour une rotation future), effacé dès que le message est traité. Un
   contenu indéchiffrable refuse le rejeu à code stable (409 `integration.message.contenu-indechiffrable`). Catégorie de rétention
   `QUARANTAINE_MESSAGES` (durée du tenant, **un an par défaut**) : la trace part, son contenu avec elle (`ON DELETE CASCADE`) ;
   l'archivage ne garde que la trace.
6. **Rejeu journalisé avec son effet.** `POST /api/v1/integration/exceptions/{id}/rejeu` (`integration.administrer`) retraite le
   message par la réception courante ; l'issue publie `MessageRejoue` dans la transaction qui la consigne, et `audit` l'inscrit au
   journal de configuration (`integration.message.rejouer`, identifiant du message et issue seulement). Un échec du journal annule
   le rejeu.
7. **Segment obligatoire absent : quarantaine.** Pour un RAS dont l'en-tête est lisible, un segment ou un champ obligatoire absent
   ou mal formé met le message en quarantaine rejouable (`integration.message.segment-obligatoire-absent`) ; seul un en-tête
   illisible est rejeté (AR).
8. **Usager jamais inscrit par la pharmacie** : non rapproché, le message est mis en quarantaine (`integration.patient.non-rapproche`).

## Précisions VM-04b
- La réservation de la trace exige l'unité de travail de l'appelant (`Propagation.MANDATORY`) : une trace `RECU` n'est jamais validée
  seule ; une trace orpheline (arrêt brutal) est purgée avec `QUARANTAINE_MESSAGES`.
- L'attente du verrou d'une trace est bornée (`lock_timeout`, 2 s par défaut) : au-delà, refus temporaire
  `integration.message.reception-occupee` (503 / ACK AR), sans trace ni quarantaine ; la source rejoue.
- Un refus que seule la source peut corriger (`RefusDuContenu` : segment obligatoire absent, identifiant source invalide — RXA-2
  non numérique ou clé plus longue que sa colonne) n'est pas proposé au rejeu depuis l'écran et son contenu n'est pas conservé ;
  un renvoi du même MSH-10 par la source le retraite (`09_integrations_hl7.md` §2, ENF-14).
- Un refus du journal de configuration pendant un rejeu annule le rejeu sous le motif `integration.message.rejeu-non-journalise`.
- `MessageEnException` n'est annoncé qu'à l'entrée d'une trace en exception (une seule annonce pour des refus répétés).
- HKDF-SHA-256 est implémenté une fois (`commun.infrastructure.chiffrement.DerivationCles`), clés dérivées inchangées.

## Conséquences
- (+) EF-22 servi par configuration ; un autre système de pharmacie se branche par un connecteur et ses correspondances.
- (+) Aucun double compte, même sous réceptions parallèles (essais `CyclicBarrier` sur PostgreSQL) ; indicateurs reproductibles.
- (+) Rejeu sans renvoi par la source, journalisé de façon indivisible ; quarantaine bornée dans le temps (Loi 25).
- (−) Le tenant tient un catalogue des médicaments dont les codes doublent ceux des antimicrobiens (`antimicrobien-inconnu` signalé).
- (−) Correspondance résolue au jour du traitement, voulu pour le rejeu.
- (−) Une source qui réutilise un identifiant d'ordre après annulation voit ses messages mis en quarantaine (choix assumé).
- (−) La fusion d'usagers (A40) ne peut pas réécrire `patient_id` : lecture par table de fusion, à traiter avec A40.

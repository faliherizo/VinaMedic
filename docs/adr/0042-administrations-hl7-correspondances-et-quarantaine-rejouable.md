# ADR 0042 — Administrations HL7 : correspondances par le référentiel, corrections ajoutées, quarantaine chiffrée rejouable

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-04](../stories/VM-04.md) · **Précise :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md),
  [ADR 0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md), [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md)
- **Écart déclaré** à la règle « la trace d'un message ne contient jamais son contenu » (ENF-021, schéma `integration` de ST-01) :
  voir « Décision », point 3.

## Contexte
VM-04 reçoit les administrations d'antibiotiques de GespharX (RAS^O17 v2.5.1) et doit : traduire les codes de la source sans
rien coder (EF-22), retrouver chaque dose au jour près dans les calculs (EF-25), acquitter, mettre en quarantaine un message dont
un code est inconnu et le **rejouer** après correction depuis l'écran d'administration (EF-21, `09_integrations_hl7.md` §2). Trois
questions structurantes : où vit la correspondance « code médicament GespharX → antimicrobien » ; comment s'inscrivent les
corrections que la source envoie (RXA-21 = `U` ou `D`) dans un historique de faits ; comment rejouer un message dont la trace, par
construction, ne garde pas le contenu.

## Options
**Correspondance du médicament**
1. **Table de correspondances propre à la pharmacie** (code source → antimicrobien, datée). Écartée : elle reproduit ce que le
   `referentiel` offre déjà (datation, remplacement sans réécriture, unicité concurrente, journal de configuration, écran MT-04,
   résolution publiée), avec un second écran à rendre accessible et à tester.
2. **Code GespharX porté par l'antimicrobien** (attribut). Écartée : ni daté, ni multiple (plusieurs présentations d'une molécule),
   ni propre à un système source — un second système de pharmacie exigerait une évolution du modèle.
3. **Correspondances du `referentiel`** vers un catalogue que le tenant **désigne pour le rôle `pharmacie.medicament`**, dont les
   valeurs portent les codes des antimicrobiens. Retenue. Voies et unités suivent le même chemin, par les catalogues que les
   paramètres de la pharmacie désignent déjà (VM-01).

**Corrections de la source**
- (a) mettre à jour ou supprimer l'administration corrigée — écartée : une donnée reçue est un fait, et un DDD/1 000
  jours-présence déjà publié deviendrait irreproductible ; (b) **nouvelle ligne qui clôt** la ligne corrigée (remplacement ou
  annulation), état calculé à la lecture — retenue.

**Rejeu**
- (i) seulement par renvoi de la source (le message en exception est retraité à son renvoi, comportement de ST-01) — conservé, mais
  insuffisant : EF-21 et le §2 demandent un rejeu par l'écran ; (ii) conserver le contenu en clair dans la trace — écartée (ENF-021,
  renseignements de santé) ; (iii) **conserver le contenu chiffré, à part, le temps de la quarantaine** — retenue.

## Décision
1. **Aucun code de GespharX dans le logiciel.** `TraductionAdministrationGestionnaire` résout, pour le système source du
   connecteur, le code médicament (RXA-5.1) par la correspondance en vigueur du catalogue désigné `pharmacie.medicament`, puis
   l'antimicrobien de ce code (`ReferentielAntimicrobiens`) ; la voie (RXR-1.1) et l'unité (RXA-7.1) par les catalogues désignés
   dans `ParametresPharmacie`. Un code sans correspondance, une cible qui ne désigne aucun antimicrobien, un catalogue non désigné :
   refus métier à code stable (`pharmacie.administration.*-sans-correspondance`, `…antimicrobien-inconnu`), jamais de valeur par
   défaut. `GET /api/v1/pharmacie/parametres` rend le catalogue désigné (`catalogueMedicamentsId`) ; sa désignation passe par
   `POST /api/v1/referentiels/designations` (journalisée par le référentiel).
2. **Historique en ajout seul** (prolonge l'ADR 0041) : `pharmacie.administration` n'accorde au rôle applicatif que
   `SELECT, INSERT` ; un déclencheur refuse `UPDATE`, `DELETE` et `TRUNCATE` hors portée plateforme. Une correction (`U`) ajoute
   une ligne `REMPLACEMENT`, une annulation (`D`, ou `U` d'une dose finalement non donnée) une ligne `ANNULATION` ; chacune
   **clôt** la ligne en vigueur par `cloture_id`, **unique** (deux corrections concurrentes : la seconde est refusée et mise en
   quarantaine, rejouable). Une ligne est en vigueur tant qu'aucune ne la clôt ; les ports publiés n'additionnent que celles-là.
   Un ajout dont l'identifiant source (ORC-3.1 + RXA-2) est déjà en vigueur est ignoré : jamais de double compte.
3. **Quarantaine chiffrée.** Le contenu d'un message mis en exception est conservé dans `integration.quarantaine`, chiffré
   AES-256-GCM (clé dérivée par HKDF de la clé maîtresse du coffre pour le tenant et l'usage « quarantaine », tenant et message en
   données authentifiées), et **effacé** dès que le message est traité (rejeu ou renvoi). La trace `integration.message` reste
   sans contenu ; la purge de la trace emporte le contenu (`ON DELETE CASCADE`). Le rejeu (`POST /api/v1/integration/exceptions/
   {id}/rejeu`, `integration.administrer`) retraite le message tel que reçu par la réception courante, est journalisé au journal
   de configuration (`integration.message.rejouer`, identifiant du message seulement), et n'est admis que pour un message en
   exception dont le contenu est conservé (409 sinon).
4. **Unité de travail propre.** `UniteDeTravailAdaptateur` ouvre toujours une transaction nouvelle (`REQUIRES_NEW`) : sous la
   transaction du journal de configuration d'un rejeu, le refus du message n'annule que son traitement, pas sa trace ni l'entrée
   du journal (ADR 0012 inchangé hors de ce cas : sans transaction englobante, le comportement est identique).
5. **Usager jamais inscrit par la pharmacie** : une administration d'un usager non rapproché est mise en quarantaine
   (`integration.patient.non-rapproche`), rejouable après son admission — contrairement aux ADT et ORU qui inscrivent.

## Conséquences
- (+) EF-22 servi par configuration : un autre système de pharmacie se branche par un connecteur et ses correspondances.
- (+) Les indicateurs passés restent reproductibles : une correction ne réécrit rien, l'état se recalcule.
- (+) Le rejeu après correction ne dépend plus d'un renvoi par la source.
- (−) Le tenant tient un catalogue des médicaments dont les codes doublent ceux des antimicrobiens ; un code sans antimicrobien
  est signalé (`antimicrobien-inconnu`), pas empêché à la saisie. À outiller (gabarit d'amorçage, contrôle de cohérence) si
  l'exploitation le demande.
- (−) La correspondance est résolue au jour du traitement (en vigueur ce jour), non au jour de l'administration : voulu pour le
  rejeu, à revoir si une correspondance doit un jour changer de cible rétroactivement.
- (−) Le contenu en quarantaine non rejoué doit être purgé par la politique de rétention (1 an, `10_securite.md`) : non branché
  dans VM-04 (reste à faire).
- (−) La fusion d'usagers (A40) ne peut pas réécrire `patient_id` : la lecture par usager survivant devra passer par la table de
  fusion du module `patient` (story qui livrera A40).

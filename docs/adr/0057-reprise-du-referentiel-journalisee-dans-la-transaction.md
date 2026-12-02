# ADR 0057 — Reprise du référentiel des antimicrobiens : annulation et correction motivées, journalisées dans la transaction

- **Statut :** Accepté · **Date :** 2026-12-02 · **Story :** [VM-01-R](../stories/VM-01-R.md) · **Exigences :** EF-19 (DV-2.18),
  EF-24 (DV-2.23), EF-34 · **Complète :** [ADR 0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md)

## Contexte
L'ADR 0041 rend l'historique du référentiel (DDD datées, périodes de surveillance) inaltérable : ni suppression, ni réécriture, ni
antidatage, même par le propriétaire de la base hors portée plateforme. Deux conséquences négatives y sont nommées : une saisie
**future** erronée (DDD datée du mois prochain, retrait de surveillance programmé) ne peut être annulée avant sa prise d'effet, et une
DDD **passée** saisie par erreur (14 au lieu de 1,4) ne se corrige pas — elle fausse la consommation (EF-08) de toute la période où
elle a été en vigueur. Le pharmacien doit pouvoir réparer une erreur sans perdre la trace de ce qui a été saisi, par qui, et pourquoi
(EF-34 : modifications de données journalisées, journaux immuables).

## Options
1. **Ligne d'annulation ou de correction ajoutée, lue par-dessus l'historique** : l'historique brut reste intouché, mais chaque
   lecture (écran, consommation, ports publiés, SQL de la population) doit appliquer les reprises ; la clé `(voie, effet_du)` d'une DDD
   annulée reste occupée et la même échéance ne peut plus être redéfinie.
2. **Réparation de la donnée, autorisée par la base seulement si une entrée motivée du journal des reprises l'accompagne dans la même
   transaction** : la DDD future est retirée, la DDD passée corrigée, la fin programmée effacée ; le journal des reprises, lui en
   ajout seul, conserve l'avant, l'après, le motif, l'auteur et l'instant.
3. **Accès en portée plateforme** (intervention de l'exploitant) : contournerait la défense de l'ADR 0041 et ne laisserait aucune
   trace métier motivée.

## Décision
**Option 2.**
- **Trois reprises**, et seulement elles : *annuler une DDD qui n'a pas encore pris effet* (date d'effet postérieure à aujourd'hui) ;
  *corriger une DDD déjà en vigueur* (quantité et unité, même voie et même date d'effet) ; *annuler un retrait de surveillance
  programmé* (fin de la dernière période postérieure à aujourd'hui : la période redevient en cours). Une DDD future se corrige en
  l'annulant puis en la redéfinissant ; une DDD en vigueur ne s'annule pas (sa période de validité a déjà servi au calcul) : elle se
  corrige ou se remplace pour l'avenir par une révision datée.
- **Motif obligatoire** (10 à 500 caractères), permission distincte **`pharmacie.reprendre`**, écriture sur la version lue
  (`If-Match`, ADR 0040), consignation au journal de configuration (`@ModificationConfiguration`) en plus du journal des reprises.
- **Journal des reprises** `pharmacie.reprise_referentiel` en ajout seul (droits `SELECT, INSERT` ; déclencheur qui refuse
  mise à jour, suppression et troncature hors portée plateforme) ; chaque entrée porte l'identifiant de transaction
  (`pg_current_xact_id()`).
- **Défense en profondeur** : le déclencheur de l'historique (ADR 0041) n'accepte la suppression d'une DDD future, la correction
  d'une DDD ou l'effacement d'une fin future que si une entrée du journal **de la même transaction** désigne exactement cette
  ligne et, pour une correction, ses nouvelles valeurs. Le rôle applicatif reçoit `DELETE` et `UPDATE (quantite, unite)` sur les DDD :
  sans entrée motivée, la base refuse comme avant.

## Conséquences
- (+) Toutes les lectures restent inchangées : consommation, ports publiés, écrans lisent la donnée réparée sans connaître les
  reprises.
- (+) Rien ne se perd : l'avant et l'après d'une reprise sont lisibles (`GET …/antimicrobiens/{id}/reprises`), datés et motivés, et ne
  s'effacent pas.
- (−) Une **correction** d'une DDD passée change, à dessein, les indicateurs déjà calculés de sa période (EF-08) : un rapport exporté
  avant la correction ne se reproduit plus à l'identique. Le journal des reprises dit quand et pourquoi ; un rapport ultérieur peut
  le citer.
- (−) Le déclencheur de l'historique s'alourdit d'une recherche dans le journal (index sur la clé de la ligne reprise et la
  transaction) ; il ne joue qu'aux écritures de reprise.
- (−) L'annulation d'une **mise sous surveillance** programmée (début futur) reste hors périmètre : elle se neutralise en retirant la
  molécule à la date suivant son début ; à reprendre si l'usage le demande.

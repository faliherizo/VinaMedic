# ADR 0063 — Annulation d'admission (ADT^A11) : le séjour entier est annulé, conservé, exclu des lectures

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VM-20](../stories/VM-20.md) · **Exigences :** EF-22 (DV-2.21) ·
  Complète ST-04 (annulations A12, A13).

## Contexte
Le jeu de messages d'eClinibase compte l'ADT^A11 (annulation d'admission), que VinaMedic mettait en exception
(`integration.evenement-non-pris-en-charge`). L'agrégat `Sejour` exigeait une admission **effective** en tête de son historique et
refusait d'annuler l'admission (`AnnulationImpossible`). Les annulations A12 et A13 marquent le mouvement visé sans l'effacer
(ST-04, règles 1 et 5). Les séjours sont lus par huit requêtes SQL (séjours de l'installation, en cours, derniers séjours,
présences, co-présences, réadmissions, ventilation, patients-jours) et par le port publié `SejoursPatient`.

## Options
1. **Annuler le premier mouvement, le séjour entier devient « annulé »**, conservé dans l'historique du patient ; projection
   `parcours.sejour.annule_le` (comme `sorti_le`), séjour exclu de chaque lecture qui alimente un indicateur ou un rattachement.
2. **Supprimer le séjour** et ses mouvements à la réception de l'A11.
3. **Mettre l'A11 en exception pour validation humaine**, comme la fusion (A40).

## Décision
**Option 1.** Règle de l'agrégat : l'admission ne s'annule que si elle est le **seul mouvement effectif** (un transfert ou une sortie
s'annulent d'abord par A12, A13) ; un séjour annulé ne reçoit plus rien (`parcours.sejour.annule`, le message est mis en exception).
L'invariant de l'historique devient : il commence par une admission ; une admission annulée n'est suivie d'aucun mouvement effectif.

- **Option 2 écartée** : l'effacement perd la trace exigée par ST-04 (un mouvement annulé reste dans l'historique) et rendrait
  orphelines les données rattachées au séjour par d'autres modules (administrations, listes de travail).
- **Option 3 écartée** : l'A11 est un événement courant de l'ADT (admission saisie par erreur) ; le différer à une personne
  contredit EF-22 (« jeu de messages accepté ») et laisserait le séjour compté dans les indicateurs jusqu'à la validation.
  La fusion (A40) reste en exception : elle touche l'identité de deux patients.

## Conséquences
- Nouvelle colonne `parcours.sejour.annule_le` (changeset `vm20-sejour-annule`), projection recalculée à chaque enregistrement.
  Lectures qui excluent le séjour annulé : par `annule_le IS NULL` — séjours de l'installation, en cours, derniers séjours,
  spécialités en cours, présences, réadmissions (index et réadmission), ventilation, patients-jours, port publié `SejoursPatient` ;
  par le mouvement d'admission annulé — co-présences. Doublures alignées ; contrats de port étendus et exécutés contre la doublure et
  PostgreSQL. La fiche du patient montre volontairement le séjour annulé (« Séjour annulé »), historique intact.
- **Port publié `RepertoireSejours`** (`parNumero`, `parId`, `enCoursLe`) : un séjour annulé n'est jamais rendu. Un résultat de
  laboratoire (ORU) ou une dose de pharmacie qui vise sa visite est donc **mis en exception** (`integration.sejour.inconnu`), rejouable
  après correction à la source, au lieu d'être rattaché à un séjour qui n'a pas eu lieu.
- **Consommation** : le séjour annulé ne compte pas dans le dénominateur (jours-présence, patients-jours) ; aucune dose ne peut lui
  être rattachée après l'annulation. Une dose reçue **avant** l'A11 reste attribuée (l'historique de pharmacie est en ajout seul) :
  écart nommé, à trancher avec le CISSS.
- **Rétention** : un séjour annulé n'a pas de sortie ; il est archivé dans la catégorie `SEJOURS_CLOS` à l'échéance de son
  annulation (`COALESCE(sorti_le, annule_le)`, changeset `retention:010-sejours-annules`).
- **Écart nommé** : une nouvelle admission (A01) du même numéro de visite après un A11 est refusée (`parcours.sejour.deja-existant`)
  : la réactivation d'une visite annulée n'est pas prise en charge ; à confirmer avec le CISSS (question Q-04).

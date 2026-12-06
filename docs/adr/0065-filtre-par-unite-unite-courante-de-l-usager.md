# ADR 0065 — Filtre par unité des alertes et des interventions : unité où l'usager séjourne aujourd'hui

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VM-26](../stories/VM-26.md) · **Exigences :** EF-04 (DV-2.3),
  EF-17 (DV-2.16) · S'appuie sur l'ADR 0003 (CQRS), l'ADR 0050 (lectures bornées) et l'ADR 0053 (listes composées à la lecture).

## Contexte
EF-04 demande que toute liste se filtre par plusieurs critères simultanés, dont l'**unité**. Ni une alerte (`decision.alerte`) ni une
intervention (`intervention.intervention`) ne portent d'unité : elles désignent un **usager**. L'unité d'un usager est une donnée de
`parcours` (séjour, mouvements ADT), qui la publie par le port `parcours.application.port.SejoursEnCours` (déjà lu par les listes
de travail, VM-09). La règle 5 d'isolation interdit à `decision` et à `intervention` de lire les tables de `parcours`.

## Options
1. **Unité courante de l'usager, résolue à la lecture** : l'application lit, par `SejoursEnCours.dansLesUnites`, les usagers en
   séjour aujourd'hui dans les unités choisies (au plus 1 000, sinon refus `…filtre.unites-trop-peuplees`, jamais de troncature), puis
   la requête SQL du module restreint ses lignes à ces usagers.
2. **Unité du constat, stockée** : l'alerte (ou l'intervention) recopie à sa création l'unité de l'usager ; le filtre devient une
   colonne indexée du module.
3. **Jointure SQL directe** sur `parcours.sejour` / `parcours.mouvement` depuis l'adaptateur de `decision` et d'`intervention`.

## Décision
**Option 1.** Le port publié de `parcours` reçoit une méthode `dansLesUnites(locataire, unites, limite)` (union des unités, borne
totale, `depasse` si une unité ou l'union dépasse la limite) ; l'adaptateur la surcharge pour qu'elle s'exécute dans une transaction
en lecture (portée du tenant). Chaque module garde son propre service `UsagersDesUnites` (aucune classe partagée entre modules) ; un
tenant dont le module `parcours` est désactivé n'a aucun usager dans aucune unité : le filtre par unité rend une liste vide, sans
erreur. Le filtre est sans effet tant qu'aucune unité n'est choisie (aucune lecture de `parcours`).

## Options écartées
- **Option 2** : exige un changement de schéma et une reprise des alertes et interventions existantes, et l'unité du constat n'est
  pas celle où la pharmacienne cherche l'usager aujourd'hui (EF-17 : localiser l'usager en alerte). Elle reste possible si le client
  demande l'historique par unité ; elle s'ajouterait alors au filtre courant sans le remplacer.
- **Option 3** : viole l'isolation des modules (règle 5) et la RLS par module ; ArchUnit et les règles de résidence la refusent.

## Conséquences
- Un usager **sorti** n'apparaît sous aucune unité ; ses alertes et interventions restent visibles sans filtre d'unité.
- Le filtre coûte une lecture de `parcours` par unité choisie (au plus 50 unités par filtre), bornée à 1 000 usagers au total ; au-delà,
  la demande est refusée (422) en invitant à restreindre la sélection.
- La pagination reste celle de la base : le filtre par usagers est une clause `patient_id = ANY(…)` de la requête paginée.
- Les choix d'unités proposés aux filtres sont lus par le module de la liste (`GET …/options`), dans le répertoire des installations
  publié par `organisation`.

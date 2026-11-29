# ADR 0053 — Listes de travail composées à la lecture ; seules les décisions du pharmacien sont conservées

- **Statut :** Accepté · **Date :** 2026-11-28 · **Story :** [VM-09](../stories/VM-09.md) · **Précise :**
  [ADR 0049](0049-ligne-du-temps-composee-a-la-lecture.md), [ADR 0050](0050-lecture-composee-bornee.md), [ADR 0040](0040-edition-concurrente-verrou-optimiste.md)

## Contexte
EF-09 demande des listes de travail « éditables par unité ou clinique ambulatoire, spécialité médicale, usager » : le pharmacien
d'unité voit sa liste, y ajoute, retire et annote un usager. EF-17 y ajoute la localisation et le parcours de l'usager en alerte
(lieu, durée, service, médecin, depuis l'ADT), un tri par âge, sexe, spécialité, motif et durée, l'export Excel et le transfert
journalisé du suivi. Les données de séjour appartiennent à `parcours`, les alertes à `decision`, la structure à `organisation`.
La population d'une unité change à chaque admission, transfert et sortie.

## Options
1. **Matérialiser les membres** (table des usagers de chaque liste, alimentée par les événements ADT et d'alerte). Lecture simple,
   mais copie de renseignements de santé dans un deuxième module, rattrapage à écrire pour chaque événement manqué, et incohérence
   visible dès qu'un mouvement est annulé ou corrigé.
2. **Liste manuelle seulement** (le pharmacien ajoute chaque usager). Aucune copie, mais la liste d'unité n'est plus « sa liste » :
   un usager admis la nuit n'y paraît pas, ce qui contredit le critère d'EF-09 et la séquence S2.
3. **Composition à la lecture** : la liste ne conserve que sa définition (nom, portée) et les **décisions** du pharmacien (entrées :
   ajout, retrait, annotation) ; ses membres sont les séjours en cours de la portée, lus par un port publié de `parcours`, plus les
   usagers ajoutés, moins les usagers retirés ; les alertes sont résumées par un port publié de `decision` en une lecture groupée.
   Retenue.

## Décision
- Tables `suivi.liste_travail`, `suivi.entree_liste`, `suivi.suivi_usager` (RLS forcée, révision ADR 0040) ; aucune donnée d'un
  autre module n'y est copiée.
- Ports publiés ajoutés dans leur module propriétaire : `parcours.SejoursEnCours` (séjours en cours d'une unité — dernier mouvement
  effectif — ou d'une spécialité, dernier séjour d'usagers, spécialités en cours), `decision.ResumesAlertes` (nombre d'alertes
  ouvertes, nouvelles du jour et priorité la plus haute par usager), `commun.PersonnesHabilitees` (comptes actifs détenant une
  permission, implémenté par `identite` : un port de `identite` lu par `suivi` aurait fermé le cycle audit → suivi → identite →
  notification → incident → audit).
- **Tri et pagination après composition**, en mémoire, sous une borne énoncée : ≤ 500 membres de la portée (sinon 422
  `suivi.liste-travail.trop-volumineuse`, jamais une liste tronquée), ≤ 500 entrées par liste, ≤ 200 listes par tenant. Les cinq clés
  de tri d'EF-17 viennent de l'ADT ; la priorité d'alerte (tri par défaut, S2) vient du résumé groupé. L'export porte
  `@LectureComposeeBornee` (ADR 0050) ; la page rend une `Page`.
- Un retrait reste en vigueur jusqu'à ce que l'usager soit ajouté de nouveau (réinscription par `POST`, sur la version courante de
  l'entrée, sans `If-Match` : l'utilisateur ne voit pas l'entrée d'un usager retiré ; l'écriture reste conditionnelle en base).
- Le transfert du suivi et la prise en charge publient `SuiviTransfere` dans une unité de travail (ADR 0012) ; `audit` l'écrit au
  journal chaîné (domaine `suivi.suivi.transferer`) de façon synchrone : l'écriture et la trace réussissent ou échouent ensemble.
- La nature de la portée (`UNITE`, `SPECIALITE`, `PERSONNELLE`) est un type fermé du code : une manière de lire l'ADT, comme une
  stratégie (08_referentiels_dynamiques §1) ; l'unité et la spécialité visées restent des données du tenant.

- **Bornes sûres en concurrence** : la borne de 500 entrées est vérifiée par le dépôt sous verrou de la ligne de la liste (`SELECT … FOR UPDATE`), celle de 200 listes sous verrou consultatif de transaction du tenant ; le comptage et l'insertion se suivent pour deux écritures simultanées (`BornesListesConcurrenceTest`). Le verrou optimiste du parent ne suffisait pas : un ajout d'entrée ne modifie pas la version de la liste.
- **Portée d'installation sur les usagers** (CLAUDE.md règle 8) : un usager est dans la portée si son dernier séjour est dans une installation où la permission de la route vaut ; sans séjour, seulement pour un utilisateur sans restriction ; hors portée → 404 (liste, export, entrées, suivi, ligne du temps de VM-08) ; le destinataire d'un suivi doit avoir l'usager dans sa propre portée.
  Écart voulu avec `parcours`, qui filtre séjour par séjour : un usager passé par A puis sorti de B est visible en partie dans la
  fiche de parcours d'un utilisateur limité à A, mais introuvable dans `suivi` (le suivi porte sur la prise en charge actuelle).
- **Écarts assumés à l'ADR 0003** (précédents : `configuration`, `identite`) : les requêtes de la liste relisent les agrégats du module (`ListeTravail` pour la portée, `EntreeListe`, `SuiviUsager`) par leurs dépôts plutôt que par des ports `…Lecture` dédiés, parce que la décision de visibilité (portée d'installation) et la composition portent sur ces mêmes objets et qu'une projection en double n'apporterait rien tant que les volumes restent bornés ; deux commandes (création d'une liste, inscription d'un usager) rendent la vue de l'objet créé pour fournir son `ETag` sans relecture. Un port de lecture sera introduit si une projection matérialisée devient nécessaire (option 1).

## Conséquences
- Positives : une admission, un transfert ou une annulation dans l'ADT se voit à la lecture suivante ; aucune donnée de santé copiée ;
  le module désactivé (parcours, decision) n'est pas lu, comme pour la ligne du temps.
- Négatives : quatre à six lectures par page (liste, unités, séjours, entrées, alertes, suivis) ; une unité de plus de 500 usagers en
  cours est refusée (ordre de grandeur d'une unité : 20 à 60 lits). Si ENF-24 n'est pas tenue au tir `vm09`, l'option 1 redeviendra à
  étudier (nouvel ADR).
- Non fait : retour automatique d'un usager retiré à l'émission d'une nouvelle alerte ; listes privées ou partagées.

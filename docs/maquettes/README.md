# Maquettes de la solution — VinaMedic

Référence visuelle des écrans du client web, rattachée aux exigences fonctionnelles `EF-01` à `EF-34` du
[dossier d'analyse](../SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/01_exigences_fonctionnelles.md) et à la
[matrice des opérations par rôle](../SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/06_matrice_operations_par_role.md)
(story [VM-25](../stories/VM-25.md)). Ce sont des **fils de fer de moyenne fidélité** : ils fixent la structure, le contenu,
les commandes, les états et le comportement ; la feuille de styles (`frontend/src/app/demarrage/styles.css`) fixe le rendu
final.

> **Exemples fictifs.** Usagers « Démo », identifiants internes courts (`5e080000`), médecins « Médecin démo », comptes
> `pharm.demo01` : aucune donnée réelle. Les installations portent les noms de l'appel d'offres, pas de données cliniques.

Chaque écran a une **fiche** (`ecrans/<écran>.md` : but, EF servies avec leur critère d'acceptation, rôles et opérations,
zones, états, comportement à 390 / 768 / 1280 / 1680 px, accessibilité, lien vers la page React) et ses **vues SVG**
(`svg/`), produites par le **générateur** (`outils/`) — jamais dessinées à la main.

## 1. Règle d'usage

1. Une story qui touche un écran suit sa maquette : mêmes zones, mêmes commandes, même ordre de lecture, mêmes états.
2. Un écart voulu se justifie dans la fiche de la story et **met la maquette à jour dans le même changement** : fiche `.md`,
   description de l'écran dans `outils/ecrans_*.py`, puis SVG régénérés (§7).
3. Un écran nouveau ajoute d'abord sa maquette (fiche, description, ligne d'index), puis son entrée dans
   `e2e/donnees/ecrans.json` et ses opérations dans la matrice par rôle.
4. Les libellés des maquettes sont ceux du catalogue `frontend/src/commun/i18n/ressources/fr-CA.json` ; un libellé
   **proposé** (élément absent de l'écran livré) est signalé par une annotation et relève d'un écart (§5).
5. Les **pastilles violettes numérotées** sont des annotations : elles renvoient à la section « Annotations » de la fiche
   et ne font pas partie de l'interface.
6. Les listes de valeurs montrées (priorités, types d'intervention, organismes…) sont des **données du tenant**
   ([ADR 0005](../adr/0005-configuration-dynamique-par-catalogues.md)) : le code ne les connaît pas.

## 2. Système de design

### 2.1 Gabarits

| Gabarit | Largeur | Structure |
|---|---|---|
| Portable | 1280 px (référence des maquettes) | Bandeau de 60 px dans le flux (« Menu », titre, « Aide », « Se déconnecter ») ; barre latérale de 256 px, groupe courant déplié ; contenu à 32 px de marge. |
| Grand écran | 1680 px | Même structure ; contenu plafonné, aucune ligne de texte au-delà de 80 caractères. |
| Tablette | 768 px | Menu replié ; tableaux dans leur région à défilement horizontal focalisable ; formulaires en deux colonnes. |
| Téléphone | 390 px | Menu replié ; une colonne ; champs et commandes pleine largeur ; chaque ligne de tableau devient une carte ; la ligne du temps devient son tableau jour par jour ; modale plein écran. |

À toutes les largeurs : **aucun défilement horizontal de la page, aucune superposition** (seule la modale `<dialog>` et son
voile recouvrent la page). Les vues 768 et 1680 px ne sont pas dessinées : elles se déduisent des règles ci-dessus et sont
décrites dans chaque fiche.

### 2.2 Couleurs et contrastes calculés

Jetons de `styles.css` (thèmes clair et sombre), plus des **jetons d'état proposés** (`succes`, `attention`, `info`,
`neutre` et leurs fonds, `fond_erreur`) pour les pastilles : la feuille de styles ne les a pas encore ; la première story qui
affiche une pastille d'état les ajoute avec ces valeurs, dans les deux thèmes. Le violet `annotation` est réservé aux
maquettes.

Calcul (`python3 docs/maquettes/outils/contrastes.py`) : luminance relative WCAG 2.x,
L = 0,2126 R + 0,7152 G + 0,0722 B, chaque canal c ∈ [0, 1] linéarisé (c / 12,92 si c ≤ 0,04045, sinon
((c + 0,055) / 1,055)^2,4) ; ratio = (L₁ + 0,05) / (L₂ + 0,05), L₁ la plus claire ; **tronqué** à deux décimales. Exemple :
texte `#1f2d3d` sur carte `#ffffff` : L = 0,0250 et 1,0000, ratio = 1,05 / 0,0750 = 13,99:1. Seuils : **4,5:1** pour le
texte (1.4.3), **3:1** pour une limite de composant ou un contour de focus (1.4.11). Le script échoue si une paire manque
son seuil.

<!-- debut-contrastes : bloc produit par outils/contrastes.py, ne pas modifier à la main -->
| Paire (thème clair) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |
|---|---|---|---:|---:|---|
| `texte` / `fond` | `#1f2d3d` | `#ffffff` | 13,99:1 | 4,5 | texte courant sur une carte |
| `texte` / `page` | `#1f2d3d` | `#f4f6fa` | 12,93:1 | 4,5 | texte courant sur la page |
| `titre` / `page` | `#10243a` | `#f4f6fa` | 14,53:1 | 4,5 | titres sur la page |
| `secondaire` / `fond` | `#3d4f63` | `#ffffff` | 8,41:1 | 4,5 | texte secondaire sur une carte |
| `secondaire` / `page` | `#3d4f63` | `#f4f6fa` | 7,77:1 | 4,5 | texte secondaire (fil d'Ariane) sur la page |
| `primaire` / `fond` | `#1d5fa8` | `#ffffff` | 6,45:1 | 4,5 | liens et boutons secondaires sur une carte |
| `primaire` / `page` | `#1d5fa8` | `#f4f6fa` | 5,96:1 | 4,5 | liens sur la page |
| `sur_primaire` / `primaire` | `#ffffff` | `#1d5fa8` | 6,45:1 | 4,5 | libellé d'un bouton principal |
| `sur_entete` / `entete` | `#ffffff` | `#10243a` | 15,72:1 | 4,5 | bandeau et barre latérale |
| `sur_entete` / `actif` | `#ffffff` | `#24476e` | 9,53:1 | 4,5 | lien courant de la barre latérale |
| `accent_entete` / `entete` | `#8cc0f5` | `#10243a` | 8,21:1 | 3,0 | repère du lien courant (limite) |
| `erreur` / `fond` | `#a4262c` | `#ffffff` | 7,26:1 | 4,5 | message d'erreur sur une carte |
| `erreur` / `fond_erreur` | `#a4262c` | `#fbe9ea` | 6,20:1 | 4,5 | pastille ou bandeau d'erreur |
| `succes` / `fond_succes` | `#1b5e20` | `#e6f2e8` | 6,83:1 | 4,5 | pastille de succès (signée, acceptée, intègre) |
| `attention` / `fond_attention` | `#6b4600` | `#fdf1d6` | 7,48:1 | 4,5 | pastille ou bandeau d'attention (en attente, avertissement) |
| `texte` / `fond_attention` | `#1f2d3d` | `#fdf1d6` | 12,47:1 | 4,5 | texte courant dans un bandeau d'attention |
| `info` / `fond_info` | `#1d5fa8` | `#e6eef8` | 5,51:1 | 4,5 | pastille ou bandeau d'information |
| `neutre` / `fond_neutre` | `#3d4f63` | `#eef1f5` | 7,42:1 | 4,5 | pastille neutre (brouillon, vue) |
| `bordure` / `fond` | `#6b7c89` | `#ffffff` | 4,31:1 | 3,0 | bordure de champ sur une carte (limite) |
| `bordure` / `page` | `#6b7c89` | `#f4f6fa` | 3,98:1 | 3,0 | bordure de champ sur la page (limite) |
| `primaire` / `fond` | `#1d5fa8` | `#ffffff` | 6,45:1 | 3,0 | contour de focus et bordure de bouton (limite) |
| `erreur` / `fond` | `#a4262c` | `#ffffff` | 7,26:1 | 3,0 | bordure d'un champ en erreur (limite) |
| `sur_annotation` / `annotation` | `#ffffff` | `#6a1b9a` | 9,39:1 | 4,5 | pastille d'annotation (maquette seulement) |

| Paire (thème sombre) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |
|---|---|---|---:|---:|---|
| `texte` / `fond` | `#e6edf3` | `#1b252e` | 13,15:1 | 4,5 | texte courant sur une carte |
| `texte` / `page` | `#e6edf3` | `#11181f` | 15,13:1 | 4,5 | texte courant sur la page |
| `titre` / `page` | `#e6edf3` | `#11181f` | 15,13:1 | 4,5 | titres sur la page |
| `secondaire` / `fond` | `#b8c4cf` | `#1b252e` | 8,76:1 | 4,5 | texte secondaire sur une carte |
| `secondaire` / `page` | `#b8c4cf` | `#11181f` | 10,07:1 | 4,5 | texte secondaire (fil d'Ariane) sur la page |
| `primaire` / `fond` | `#8cc0f5` | `#1b252e` | 8,12:1 | 4,5 | liens et boutons secondaires sur une carte |
| `primaire` / `page` | `#8cc0f5` | `#11181f` | 9,34:1 | 4,5 | liens sur la page |
| `sur_primaire` / `primaire` | `#11181f` | `#8cc0f5` | 9,34:1 | 4,5 | libellé d'un bouton principal |
| `sur_entete` / `entete` | `#e6edf3` | `#0b1a2a` | 14,86:1 | 4,5 | bandeau et barre latérale |
| `sur_entete` / `actif` | `#e6edf3` | `#1f3d5e` | 9,41:1 | 4,5 | lien courant de la barre latérale |
| `accent_entete` / `entete` | `#8cc0f5` | `#0b1a2a` | 9,17:1 | 3,0 | repère du lien courant (limite) |
| `erreur` / `fond` | `#ff9c9c` | `#1b252e` | 7,76:1 | 4,5 | message d'erreur sur une carte |
| `erreur` / `fond_erreur` | `#ff9c9c` | `#3d1f22` | 7,39:1 | 4,5 | pastille ou bandeau d'erreur |
| `succes` / `fond_succes` | `#9fdcae` | `#1d3326` | 8,57:1 | 4,5 | pastille de succès (signée, acceptée, intègre) |
| `attention` / `fond_attention` | `#f5c46b` | `#3a2e14` | 8,21:1 | 4,5 | pastille ou bandeau d'attention (en attente, avertissement) |
| `texte` / `fond_attention` | `#e6edf3` | `#3a2e14` | 11,24:1 | 4,5 | texte courant dans un bandeau d'attention |
| `info` / `fond_info` | `#8cc0f5` | `#1a2c40` | 7,42:1 | 4,5 | pastille ou bandeau d'information |
| `neutre` / `fond_neutre` | `#b8c4cf` | `#26323d` | 7,36:1 | 4,5 | pastille neutre (brouillon, vue) |
| `bordure` / `fond` | `#8a99a6` | `#1b252e` | 5,32:1 | 3,0 | bordure de champ sur une carte (limite) |
| `bordure` / `page` | `#8a99a6` | `#11181f` | 6,12:1 | 3,0 | bordure de champ sur la page (limite) |
| `primaire` / `fond` | `#8cc0f5` | `#1b252e` | 8,12:1 | 3,0 | contour de focus et bordure de bouton (limite) |
| `erreur` / `fond` | `#ff9c9c` | `#1b252e` | 7,76:1 | 3,0 | bordure d'un champ en erreur (limite) |
| `sur_annotation` / `annotation` | `#11181f` | `#e1bee7` | 10,83:1 | 4,5 | pastille d'annotation (maquette seulement) |
<!-- fin-contrastes -->

Règles : **jamais la couleur seule** (un état s'écrit : « Nouvelle », « En attente de réponse », « R — résistant ») ; toute
commande porte une bordure `bordure`, `primaire` ou `erreur` (≥ 3:1) ; sur le bandeau foncé, le focus prend la couleur du
texte du bandeau. Les maquettes sont rendues dans le thème clair ; le thème sombre applique les mêmes ratios (tableau
ci-dessus).

### 2.3 Cibles, espacements, composants

- **44 px** au minimum pour tout lien, bouton, champ, case (case de 24 px dans une cible de 44 px) ; deux commandes voisines
  jamais collées (12 px dans les maquettes, 8 px au moins).
- Champ : étiquette **au-dessus**, aide dessous, erreur « Erreur : … » qui dit quoi corriger, reliée par
  `aria-describedby`, bordure `erreur`.
- Bouton principal (un par zone), secondaire, destructeur (ouvre toujours une confirmation). Le libellé d'une action de
  ligne nomme son objet (« Reporter — <règle> ») ; la maquette en montre le début.
- Tableau : `caption`, `th scope`, nombres alignés à droite, pagination côté serveur de dix éléments.
- Modale : `<dialog>` + `showModal()`, titre `h2`, « Fermer », focus piégé puis rendu à l'élément d'origine.
- Graphique : jamais seul — valeurs écrites et tableau équivalent.

### 2.4 États (chaque fiche les décrit)

Chargement (`role="status"`, `aria-busy`), vide (phrase qui dit ce qui manque et la commande pour commencer), erreur
(`role="alert"`, saisie conservée), refus (commande **absente**, pas grisée ; autre tenant → 404), modale ouverte, conflit
de version (`AlerteConflitVersion` : « Modifié entre-temps par une autre personne », EF-03).

## 3. Index des écrans

29 écrans, 43 vues SVG : 29 à 1280 px, 8 à 390 px (écrans principaux), 6 avec une modale ouverte.

| # | Écran (fiche) | Route | Page React | EF | Vues |
|---|---|---|---|---|---|
| 01 | [Connexion](ecrans/01-connexion.md) | `/connexion` | `identite/ui/page/PageConnexion.tsx` | EF-30, 32, 33 | [1280](svg/01-connexion-1280.svg) · [390](svg/01-connexion-390.svg) |
| 02 | [Second facteur du compte](ecrans/02-second-facteur.md) | `/compte/second-facteur` | `identite/ui/page/PageSecondFacteur.tsx` | EF-33 | [1280](svg/02-second-facteur-1280.svg) |
| 03 | [Tableau de bord](ecrans/03-tableau-de-bord.md) | `/` | `commun/ui/page/PageTableauDeBord.tsx` | EF-11, 20 | [1280](svg/03-tableau-de-bord-1280.svg) |
| 04 | [Recherche de patients](ecrans/04-recherche-usagers.md) | `/patients` | `patient/ui/page/PageRecherchePatients.tsx` | EF-17 | [1280](svg/04-recherche-usagers-1280.svg) |
| 05 | [Fiche de l'usager — ligne du temps](ecrans/05-fiche-usager.md) | `/patients/:id` | `patient/ui/page/PageFichePatient.tsx` | EF-03, 09, 12, 13, 17, 25, 26, 28 | [1280](svg/05-fiche-usager-1280.svg) · [390](svg/05-fiche-usager-390.svg) · [modale](svg/05-fiche-usager-1280-modale.svg) |
| 06 | [Séjours](ecrans/06-sejours.md) | `/parcours/sejours` | `parcours/ui/page/PageSejours.tsx` | EF-04, 17 | [1280](svg/06-sejours-1280.svg) |
| 07 | [Réadmissions](ecrans/07-readmissions.md) | `/parcours/readmissions` | `parcours/ui/page/PageReadmissions.tsx` | EF-17 | [1280](svg/07-readmissions-1280.svg) |
| 08 | [Listes de travail](ecrans/08-listes-travail.md) | `/listes-travail` | `suivi/ui/page/PageListesTravail.tsx` | EF-04, 09, 11, 17 | [1280](svg/08-listes-travail-1280.svg) · [390](svg/08-listes-travail-390.svg) · [modale](svg/08-listes-travail-1280-modale.svg) |
| 09 | [Alertes](ecrans/09-alertes.md) | `/antibiogouvernance/alertes` | `decision/ui/page/PageAlertes.tsx` | EF-04, 10, 11, 17, 24, 29 | [1280](svg/09-alertes-1280.svg) · [390](svg/09-alertes-390.svg) · [modale](svg/09-alertes-1280-modale.svg) |
| 10 | [Antibioprophylaxie chirurgicale](ecrans/10-antibioprophylaxie.md) | `/antibiogouvernance/antibioprophylaxie` | `decision/ui/page/PageAntibioprophylaxie.tsx` | EF-28 | [1280](svg/10-antibioprophylaxie-1280.svg) |
| 11 | [Interventions](ecrans/11-interventions.md) | `/antibiogouvernance/interventions` | `intervention/ui/page/PageInterventions.tsx` | EF-04, 08, 13, 17 | [1280](svg/11-interventions-1280.svg) · [390](svg/11-interventions-390.svg) · [modale](svg/11-interventions-1280-modale.svg) |
| 12 | [Notes évolutives](ecrans/12-notes-evolutives.md) | `/antibiogouvernance/interventions/:id/notes` | `intervention/ui/page/PageNotesIntervention.tsx` | EF-14, 15, 16 | [1280](svg/12-notes-evolutives-1280.svg) · [390](svg/12-notes-evolutives-390.svg) · [modale](svg/12-notes-evolutives-1280-modale.svg) |
| 13 | [Consommation des antimicrobiens](ecrans/13-consommation.md) | `/consommation` | `consommation/ui/page/PageConsommation.tsx` | EF-04, 08, 19, 25 | [1280](svg/13-consommation-1280.svg) · [390](svg/13-consommation-390.svg) |
| 14 | [Antibiogramme cumulé](ecrans/14-antibiogramme-cumule.md) | `/microbiologie/antibiogramme-cumule` | `microbiologie/ui/page/PageAntibiogrammeCumule.tsx` | EF-06, 07, 18 | [1280](svg/14-antibiogramme-cumule-1280.svg) |
| 15 | [Rapports](ecrans/15-rapports.md) | `/rapports` | `rapport/ui/page/PageRapports.tsx` | EF-04 à 08, 27 | [1280](svg/15-rapports-1280.svg) · [390](svg/15-rapports-390.svg) |
| 16 | [Rapports préconfigurés](ecrans/16-rapports-preconfigures.md) | `/administration/modeles-rapport` | `rapport/ui/page/PageModelesRapport.tsx` | EF-05 | [1280](svg/16-rapports-preconfigures-1280.svg) |
| 17 | [Antimicrobiens](ecrans/17-antimicrobiens.md) | `/administration/antimicrobiens` | `pharmacie/ui/page/PageAntimicrobiens.tsx` | EF-02, 19, 24, 34 | [1280](svg/17-antimicrobiens-1280.svg) |
| 18 | [Règles de dépistage](ecrans/18-regles-depistage.md) | `/administration/regles-depistage` | `decision/ui/page/PageReglesDepistage.tsx` | EF-10, 19, 23, 28, 29 | [1280](svg/18-regles-depistage-1280.svg) · [modale](svg/18-regles-depistage-1280-modale.svg) |
| 19 | [Catalogues et correspondances](ecrans/19-catalogues.md) | `/administration/catalogues` | `referentiel/ui/page/PageCatalogues.tsx` | EF-02, 22 | [1280](svg/19-catalogues-1280.svg) |
| 20 | [Modèles de note](ecrans/20-modeles-notes.md) | `/administration/modeles-notes` | `intervention/ui/page/PageModelesNotes.tsx` | EF-14, 15, 16 | [1280](svg/20-modeles-notes-1280.svg) |
| 21 | [Dépôt des notes au dossier](ecrans/21-depots-notes.md) | `/administration/depots-notes` | `intervention/ui/page/PageDepotsNotes.tsx` | EF-14, 21 | [1280](svg/21-depots-notes-1280.svg) |
| 22 | [Intégration des systèmes sources](ecrans/22-integration.md) | `/administration/integration` | `integration/ui/page/PageIntegration.tsx` | EF-21, 22 | [1280](svg/22-integration-1280.svg) |
| 23 | [Paramètres du laboratoire](ecrans/23-laboratoire.md) | `/administration/laboratoire` | `laboratoire/ui/page/PageLaboratoire.tsx` | EF-12, 22 | [1280](svg/23-laboratoire-1280.svg) |
| 24 | [Installations et unités](ecrans/24-installations.md) | `/administration/installations` | `organisation/ui/page/PageInstallations.tsx` | EF-02, 09, 27 | [1280](svg/24-installations-1280.svg) |
| 25 | [Accès et rôles](ecrans/25-acces.md) | `/administration/acces` | `identite/ui/page/PageAcces.tsx` | EF-30, 31 | [1280](svg/25-acces-1280.svg) |
| 26 | [Annuaire et second facteur](ecrans/26-annuaire.md) | `/administration/annuaire` | `identite/ui/page/PageAnnuaire.tsx` | EF-30, 31, 33 | [1280](svg/26-annuaire-1280.svg) |
| 27 | [Journal de configuration](ecrans/27-journal-configuration.md) | `/administration/journal` | `audit/ui/page/PageJournal.tsx` | EF-34 | [1280](svg/27-journal-configuration-1280.svg) |
| 28 | [Journal des accès](ecrans/28-journal-acces.md) (**cible**, VM-21) | proposée : `/administration/journal-acces` | à créer | EF-34 | [1280](svg/28-journal-acces-1280.svg) |
| 29 | [Aide](ecrans/29-aide.md) | `/aide` | `configuration/ui/page/PageAide.tsx` | EF-01 | [1280](svg/29-aide-1280.svg) |

Chemins des pages relatifs à `frontend/src/`.

### Écrans livrés sans maquette (socle, hors EF-01 à EF-34)

Ces écrans viennent du socle et ne servent aucune EF du dossier, ou seulement de façon transversale ; ils suivent le système
de design ci-dessus sans fiche propre : types d'identifiant et paramètres des patients (ADR 0006), formulaires, tableau de
bord de l'organisation, notifications, rétention et archives, export complet des données (portabilité), preuves de
vérification (consultations sensibles — partie d'EF-34, reprise par la fiche 28), événements de sécurité, migration des
données, aides de l'organisation (complément de la fiche 29), vitrine publique et console de la plateforme (superadmin,
sans accès aux données de santé).

## 4. Matrice EF → écrans

| EF | Exigence (résumé) | Écran(s) | Remarque |
|---|---|---|---|
| EF-01 | Interface en français, aide par écran | **Tous** ; [29 Aide](ecrans/29-aide.md) | Transversale : chaque libellé des maquettes vient du catalogue fr-CA ; aide en modale sur chaque écran. Écarts E-01 à E-03. |
| EF-02 | Terminologie configurable | [19](ecrans/19-catalogues.md), [17](ecrans/17-antimicrobiens.md), [24](ecrans/24-installations.md) | Libellés et abréviations du tenant, affichés partout. |
| EF-03 | Consultation pendant l'édition, conflit détecté | [05](ecrans/05-fiche-usager.md) et toute modale d'écriture | Transversale : état « conflit de version » (§2.4). |
| EF-04 | Filtres combinés à valeurs multiples, portés par l'URL | [13](ecrans/13-consommation.md), [15](ecrans/15-rapports.md), [09](ecrans/09-alertes.md), [11](ecrans/11-interventions.md), [08](ecrans/08-listes-travail.md), [06](ecrans/06-sejours.md) | Servie par 13 et 15, et par 09, 11 et 08 depuis VM-26 (écarts E-04 à E-06 comblés) ; écart E-07. |
| EF-05 | Rapports préconfigurés et ad hoc | [15](ecrans/15-rapports.md), [16](ecrans/16-rapports-preconfigures.md) | — |
| EF-06 | Exports PDF, Excel, CSV | [15](ecrans/15-rapports.md), [14](ecrans/14-antibiogramme-cumule.md) | Écart E-14. |
| EF-07 | Rapports graphiques, tris, alertes, interventions, résistance | [15](ecrans/15-rapports.md), [14](ecrans/14-antibiogramme-cumule.md) | — |
| EF-08 | DDD, DOT, LOT ; types d'intervention et taux d'acceptation | [13](ecrans/13-consommation.md), [15](ecrans/15-rapports.md), [11](ecrans/11-interventions.md) | Écart E-13 (taux d'acceptation). |
| EF-09 | Listes de travail éditables | [08](ecrans/08-listes-travail.md), [05](ecrans/05-fiche-usager.md), [24](ecrans/24-installations.md) | — |
| EF-10 | Aide à la décision, suggestions | [09](ecrans/09-alertes.md), [18](ecrans/18-regles-depistage.md) | — |
| EF-11 | Alertes : nouvelles, priorité, impertinence, report | [09](ecrans/09-alertes.md), [08](ecrans/08-listes-travail.md), [03](ecrans/03-tableau-de-bord.md) | Écart E-15 (accueil). |
| EF-12 | Ligne du temps de l'usager | [05](ecrans/05-fiche-usager.md), [23](ecrans/23-laboratoire.md) | — |
| EF-13 | Interventions et leur trace | [11](ecrans/11-interventions.md), [05](ecrans/05-fiche-usager.md) | Écart E-10. |
| EF-14 | Notes préétablies, PDF, dépôt au dossier | [12](ecrans/12-notes-evolutives.md), [20](ecrans/20-modeles-notes.md), [21](ecrans/21-depots-notes.md) | — |
| EF-15 | Signature électronique | [12](ecrans/12-notes-evolutives.md), [20](ecrans/20-modeles-notes.md) | — |
| EF-16 | Contenu minimal de la note, codes à barres | [12](ecrans/12-notes-evolutives.md), [20](ecrans/20-modeles-notes.md) | Contenu porté par le PDF/A, pas par l'écran. |
| EF-17 | Localiser, suivre le parcours, trier, exporter, transférer | [08](ecrans/08-listes-travail.md), [05](ecrans/05-fiche-usager.md), [06](ecrans/06-sejours.md), [07](ecrans/07-readmissions.md), [04](ecrans/04-recherche-usagers.md), [09](ecrans/09-alertes.md), [11](ecrans/11-interventions.md) | Écarts E-08 à E-11. |
| EF-18 | Antibiogrammes cumulés | [14](ecrans/14-antibiogramme-cumule.md) | — |
| EF-19 | Circulaire 2011-021, guide A.P.E.S. 2021 | [17](ecrans/17-antimicrobiens.md), [18](ecrans/18-regles-depistage.md), [13](ecrans/13-consommation.md) | **Partielle** : données versionnées servies ; aucun écran ne présente les indicateurs exigés comme tels (écart E-17, VM-23). |
| EF-20 | Programme complet en temps réel (P1 à P6) | Transversale : P1 [22](ecrans/22-integration.md) · P2 [09](ecrans/09-alertes.md) · P3 [08](ecrans/08-listes-travail.md), [11](ecrans/11-interventions.md) · P4 [12](ecrans/12-notes-evolutives.md) · P5 [13](ecrans/13-consommation.md), [15](ecrans/15-rapports.md) · P6 [18](ecrans/18-regles-depistage.md), [19](ecrans/19-catalogues.md) ; [03](ecrans/03-tableau-de-bord.md) | Aucun écran propre : l'exigence est la chaîne des écrans (écart E-18, VM-24). |
| EF-21 | Interopérabilité HL7 | [22](ecrans/22-integration.md), [21](ecrans/21-depots-notes.md) | **Principalement serveur** (réception MLLP, ACK) : l'écran ne montre que la surveillance, les exceptions et le rejeu. |
| EF-22 | Interfaces des cinq systèmes | [22](ecrans/22-integration.md), [19](ecrans/19-catalogues.md), [23](ecrans/23-laboratoire.md) | Écart E-20. |
| EF-23 | Paramètres de dépistage faciles à configurer | [18](ecrans/18-regles-depistage.md) | Écart E-16. |
| EF-24 | Antibiotiques sous surveillance | [17](ecrans/17-antimicrobiens.md), [09](ecrans/09-alertes.md) | — |
| EF-25 | Consommation par usager au jour près | [05](ecrans/05-fiche-usager.md), [13](ecrans/13-consommation.md) | — |
| EF-26 | Antibiotiques avant et pendant l'infection | [05](ecrans/05-fiche-usager.md) | — |
| EF-27 | Corrélations par niveau | [15](ecrans/15-rapports.md), [24](ecrans/24-installations.md) | — |
| EF-28 | Antibioprophylaxie chirurgicale | [10](ecrans/10-antibioprophylaxie.md), [05](ecrans/05-fiche-usager.md), [18](ecrans/18-regles-depistage.md) | — |
| EF-29 | Avertissement de prescription | [09](ecrans/09-alertes.md), [18](ecrans/18-regles-depistage.md) | — |
| EF-30 | LDAPS ou local | [01](ecrans/01-connexion.md), [26](ecrans/26-annuaire.md), [25](ecrans/25-acces.md) | — |
| EF-31 | RBAC, révocation par groupe | [25](ecrans/25-acces.md), [26](ecrans/26-annuaire.md) | — |
| EF-32 | Politique de mot de passe, réinitialisation | [01](ecrans/01-connexion.md) | — |
| EF-33 | MFA hors réseau | [01](ecrans/01-connexion.md), [02](ecrans/02-second-facteur.md), [26](ecrans/26-annuaire.md) | — |
| EF-34 | Journaux immuables, accès restreint | [27](ecrans/27-journal-configuration.md), [28 (cible)](ecrans/28-journal-acces.md), [17](ecrans/17-antimicrobiens.md) | Écart E-19 (VM-21). La chaîne d'empreintes est serveur. |

Toutes les EF ont au moins un écran ; aucune n'est purement serveur, mais trois n'ont pas d'écran propre : **EF-20**
(chaîne des écrans P1 à P6), **EF-21** (surtout serveur : l'écran n'en montre que la surveillance) et **EF-19** (servie par
des données versionnées, sans écran d'indicateurs réglementaires).

## 5. Écarts entre maquettes et écrans livrés

Relevés le 5 décembre 2026 sur `develop` (`a00b8dc`), par lecture des pages React, des routes, du catalogue fr-CA et des
requêtes du serveur ; **aucun écran n'a été exécuté**. Gravité : **Majeure** — un critère d'acceptation du dossier n'est
pas servi à l'écran, ou une règle de la matrice par rôle n'est pas appliquée ; **Mineure** — l'exigence est servie, mais
moins bien que la maquette (ergonomie, cohérence, export de commodité).

| # | EF | Écran | Écart constaté (exigence → écran livré) | Gravité | Story |
|---|---|---|---|---|---|
| <a id="e-01"></a>E-01 | EF-01 | Tous ; 25, 22 | Parité fr-CA / en-CA non vérifiée côté client ; libellés de menu différents du titre de leur page (« Recherche patient » / « Recherche de patients », « Utilisateurs et rôles » / « Accès et rôles », « Flux et exceptions » / « Intégration des systèmes sources », « Rétention des traces » / « Conservation et archivage ») ; aucun sélecteur de langue visible (à confirmer : la langue pourrait suivre le navigateur). | Mineure | VM-22 |
| <a id="e-02"></a>E-02 | EF-01, EF-02 | 04, 05, menu | Le dossier, la matrice et les écrans d'antibiogouvernance disent « usager » ; le groupe « Patients », « Recherche patient », « Fiche patient », « Paramètres des patients » et la colonne « Patient (identifiant interne) » disent « patient ». | Mineure | VM-22 |
| <a id="e-03"></a>E-03 | EF-01 | 27, 07, notifications, formulaires | Vestiges de PCI visibles : types de notification `ALERTE_PORTEUR` et « Complication saisie », aide du filtre « Famille » qui cite « analytique.indicateur », « (A.4.11) » dans l'explication des réadmissions, écran « Formulaires d'événement ». | Mineure | nouvelle story : retrait des vestiges PCI de l'interface |
| <a id="e-04"></a>E-04 | EF-04 | 09 Alertes | Filtres à valeur unique (état, priorité) ; ni unité, ni règle, ni médecin, ni usager ; filtres non portés par l'URL. | Majeure | [VM-26](../stories/VM-26.md) — **comblé** : état, priorité, règle, unité à valeurs multiples, portés par l'URL ; médecin hors périmètre (absent de la maquette 09) |
| <a id="e-05"></a>E-05 | EF-04 | 11 Interventions | Filtres à valeur unique (type, résultat) ; ni période, ni unité, ni médecin ; seul `patientId` est lu dans l'URL. | Majeure | [VM-26](../stories/VM-26.md) — **comblé** : type, résultat, unité à valeurs multiples, période du/au, portés par l'URL ; médecin hors périmètre (absent de la maquette 11) |
| <a id="e-06"></a>E-06 | EF-04, EF-17 | 08 Listes de travail | Seul filtre : « Usagers en alerte seulement » ; aucun filtre médecin, motif, spécialité (écart déjà nommé par VM-18) ; filtres non portés par l'URL ; tableau de 12 colonnes à défilement horizontal, que la maquette regroupe en 9. | Majeure | [VM-26](../stories/VM-26.md) — **comblé** : médecin, motif, spécialité à valeurs multiples et « en alerte », liste, tri, filtres et page portés par l'URL ; tableau en 9 colonnes |
| <a id="e-07"></a>E-07 | EF-04, EF-17 | 06 Séjours | Spécialité, médecin et sexe saisis comme **codes** à valeur unique, au lieu de listes de valeurs ; critères non portés par l'URL. | Mineure | VM-19 |
| <a id="e-08"></a>E-08 | EF-17 | 08, 06, 05 | Le motif d'admission (PV2-3) n'est pas reçu : colonne « Motif » vide, tri par motif sans effet, aucun filtre par motif. | Majeure | VM-19 |
| <a id="e-09"></a>E-09 | EF-17, EF-11 | 09 Alertes | Le tableau n'affiche ni l'usager ni son lieu : il faut ouvrir chaque dossier pour localiser l'usager en alerte. | Majeure | [VM-27](../stories/VM-27.md) — **comblé** : colonne « Usager et lieu » (identifiant court, unité et code d'installation du séjour en cours, dans la portée de l'utilisateur) |
| <a id="e-10"></a>E-10 | EF-13, EF-17 | 11 Interventions | Hors filtre par usager, la liste n'indique ni l'usager ni son lieu. | Majeure | [VM-27](../stories/VM-27.md) — **comblé** : colonne « Usager et lieu », lien vers la fiche |
| <a id="e-11"></a>E-11 | EF-17, EF-11 | 05 Fiche de l'usager | La fiche ne montre pas les alertes ouvertes de l'usager (l'API les filtre déjà par usager). | Majeure | [VM-27](../stories/VM-27.md) — **comblé** : section « Alertes ouvertes de l'usager », lien vers la liste filtrée |
| <a id="e-12"></a>E-12 | EF-11 (matrice) | 09 Alertes | La matrice limite `alerte.lire` / `alerte.traiter` du pharmacien d'unité à **son unité** ; la requête `ListerAlertesRequete` ne porte aucune portée d'unité (à confirmer par un essai). | Majeure | nouvelle story : portée par unité des alertes |
| <a id="e-13"></a>E-13 | EF-08 | 11, 15 | Aucun **taux d'acceptation** : le rapport des interventions compte par type et résultat, l'écran Interventions n'a aucun indicateur. | Majeure | VM-23 |
| <a id="e-14"></a>E-14 | EF-06 | 14, 13, 06 | Antibiogramme cumulé exportable en CSV et Excel, pas en PDF ; écran Consommation sans export (il faut passer par Rapports) ; Séjours sans export Excel. | Mineure | nouvelle story : exports manquants |
| <a id="e-15"></a>E-15 | EF-11, EF-20 | 03 Tableau de bord | Seuls deux indicateurs d'interface (exceptions, connecteurs) ; rien sur les alertes du jour, les interventions en attente, les usagers suivis. | Mineure | nouvelle story : indicateurs d'antibiogouvernance au tableau de bord |
| <a id="e-16"></a>E-16 | EF-23 | 18 Règles de dépistage | Paramètres saisis en **codes séparés par des virgules** (molécules, classes ATC, voie, unité, analyse, types de chirurgie) au lieu de listes de valeurs des référentiels. | Mineure | nouvelle story : paramètres des règles choisis dans les référentiels |
| <a id="e-17"></a>E-17 | EF-19 | 13, 15, 18 | Aucun écran ne présente les indicateurs et règles exigés par la circulaire 2011-021 et le guide A.P.E.S. 2021 comme tels (liste, conformité). | Majeure | VM-23 |
| <a id="e-18"></a>E-18 | EF-20 | Tous | P2 → P3 → P4 s'enchaînent (« Intervenir », « Notes évolutives ») ; P1 à P6 ne sont pas prouvés de bout en bout. | Mineure | VM-24 |
| <a id="e-19"></a>E-19 | EF-34 | 28 (cible), 27 | Aucun écran des accès et tentatives ; le journal de configuration couvre les modifications, les preuves de vérification les consultations sensibles. | Majeure | VM-21 |
| <a id="e-20"></a>E-20 | EF-22 | 22 Intégration | Les connecteurs eClinibase, Med-Urge et Stat-Urgence existent comme systèmes sources, mais leur jeu de messages n'est pas prouvé et l'écran ne le dit pas. | Majeure | VM-20 |
| <a id="e-21"></a>E-21 | EF-04 | 13 Consommation | Médecins prescripteurs saisis comme identifiants, alors que Rapports propose des cases (écart nommé par VM-18). | Mineure | nouvelle story (suite de VM-18) |

## 6. Générateur

| Fichier | Rôle |
|---|---|
| `outils/palette.py` | Jetons (clairs, sombres) et paires de contraste vérifiées |
| `outils/contrastes.py` | Calcule les ratios et réécrit le bloc du §2.2 ; échoue sous un seuil |
| `outils/navigation.py` | Groupes et liens de la barre latérale (`routes.tsx`), profils de rôle |
| `outils/dsl.py` | Vocabulaire de description d'un écran (champs, tableau, section, modale…) |
| `outils/ecrans_cliniques.py`, `outils/ecrans_configuration.py` | Description des 29 écrans (données seulement) |
| `outils/rendu.py`, `outils/toile.py` | Mise en page portable / téléphone, dessin SVG, détection des débordements |
| `outils/generer_maquettes.py` | Écrit les SVG ; `--verifier` échoue si un SVG diffère de la sortie du générateur |

Chaque SVG est autonome (`role="img"`, `<title>`, `<desc>`, `lang="fr-CA"`, styles internes, aucune ressource distante).
Le générateur échoue si un texte dépasse son conteneur, si un rectangle sort de la toile, si un SVG n'est pas du XML bien
formé ou si un SVG du dossier n'a plus d'écran. Python 3 standard, sans dépendance.

## 7. Régénérer

```bash
python3 docs/maquettes/outils/contrastes.py              # recalcule le §2.2 (échoue sous 4,5:1 / 3:1)
python3 docs/maquettes/outils/generer_maquettes.py       # écrit docs/maquettes/svg/*.svg
python3 docs/maquettes/outils/generer_maquettes.py --verifier   # contrôle : SVG du dépôt = sortie du générateur
```

Sortie déterministe : deux exécutions donnent les mêmes octets (aucune date, aucun aléa).

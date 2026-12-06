# 17 — Antimicrobiens

| | |
|---|---|
| Exigences | EF-24, EF-02, EF-19, EF-34 |
| Route | `/administration/antimicrobiens` |
| Page React | `frontend/src/pharmacie/ui/page/PageAntimicrobiens.tsx` |
| Permission (code) | `pharmacie.lire` ; écriture par permission du référentiel |
| Rôle de la maquette | Superutilisateur |
| Maquettes | [portable, 1280 px](../svg/17-antimicrobiens-1280.svg) |
| Écarts | aucun relevé |

![Antimicrobiens, portable](../svg/17-antimicrobiens-1280.svg)

## But

Tenir le référentiel des antimicrobiens : abréviation locale, code ATC, DDD datées par voie, molécules sous surveillance.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-24 | Sélection des antibiotiques sous surveillance | Liste configurable ; une molécule retirée cesse d'alerter | liste configurable ; une molécule retirée cesse d'alerter |
| EF-02 | La terminologie de l'établissement est configurable : précautions additionnelles, abréviations des pathogènes et des antibiotiques, noms des surveillances et des secteurs | Un superutilisateur renomme une abréviation ; tous les écrans et rapports l'affichent sans redéploiement | abréviations des antibiotiques renommables, affichées partout sans redéploiement |
| EF-19 | Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 ; adaptation aux changements réglementaires | Indicateurs et règles exigés présents ; tout seuil ou définition est une donnée versionnée | DDD et sélection datées, versionnées |
| EF-34 | Journalisation : accès, tentatives, modifications de données, actions administratives ; journaux immuables, accès restreint | Chaîne d'empreintes ; toute altération détectée ; lecture réservée | reprise d'une saisie motivée et journalisée |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `referentiel.gerer` : Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouvel antimicrobien », « Modifier les paramètres » (catalogues des voies et unités).
2. Tableau : antimicrobien (abréviation), code ATC (classe), DDD en vigueur, surveillance, actions « Modifier », « DDD », « Placer sous surveillance » / « Retirer de la surveillance », « Reprendre une saisie ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucun antimicrobien n'est encore configuré pour votre organisation. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Création, modification, DDD (historique), surveillance (périodes), reprise (motif de 10 à 500 caractères). |

## Comportement responsive

390 px : molécules en cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- État de surveillance écrit (« Sous surveillance »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Historique en ajout seul ; une valeur révisée ne réécrit jamais le passé.

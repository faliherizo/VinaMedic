# 13 — Consommation des antimicrobiens

| | |
|---|---|
| Exigences | EF-08, EF-25, EF-04, EF-19 |
| Route | `/consommation` (filtres portés par l'URL) |
| Page React | `frontend/src/consommation/ui/page/PageConsommation.tsx` |
| Permission (code) | `consommation.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/13-consommation-1280.svg) · [téléphone, 390 px](../svg/13-consommation-390.svg) |
| Écarts | [E-14](../README.md#e-14), [E-17](../README.md#e-17), [E-21](../README.md#e-21) |

![Consommation des antimicrobiens, portable](../svg/13-consommation-1280.svg)

## But

Mesurer la consommation (DDD, DOT, LOT pour 1 000 jours-présence) d'une population et d'une période, ventilée.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-08 | Calcul et rapports DDD, DOT, LOT par période, unité, molécule, classe (ATC) ; types d'intervention et taux d'acceptation | Jeu de référence : valeurs attendues calculées à la main, égalité au centième | DDD, DOT, LOT par période, unité, molécule, classe ATC, au centième |
| EF-25 | Consommation par patient au jour près : molécule, quantité administrée, fréquence, voie | Une administration HL7 se retrouve au jour près dans la ligne du temps et les calculs | administrations au jour près dans les calculs ; non calculables comptées à part |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | filtres combinés à valeurs multiples (installation, unité, molécule, classe ATC, voie, médecin), portés par l'URL |
| EF-19 | Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 ; adaptation aux changements réglementaires | Indicateurs et règles exigés présents ; tout seuil ou définition est une donnée versionnée | indicateurs exigés (proposé, VM-23) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `rapport.executer` : Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil., Rapports.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Période (du, au inclus, 366 jours au plus), « Ventiler par », « Afficher la consommation ».
2. « Affiner la population » (panneau repliable) : installations, unités, molécules, voies (cases), classes ATC (préfixes), médecins prescripteurs (identifiants).
3. Tableau : population, jours-présence, DDD, DDD/1 000, DOT, DOT/1 000, LOT, LOT/1 000, administrations ; total en tête.
4. Bandeau « Administrations non calculables » avec motif et effet.
5. Exports (proposés).

## États

| État | Présentation |
|---|---|
| Vide | « Aucune consommation d'antimicrobien pour ces filtres et cette période. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Chaque erreur dit quoi corriger (« La période ne peut dépasser 366 jours : rapprochez les deux dates. »). |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : champs d'une colonne, chaque ligne de population en carte. 768 px : tableau à défilement contenu. 1280 et 1680 px : tableau complet. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le panneau de filtres est un `details`/`summary` qui annonce le nombre de filtres actifs.
- Nombres alignés à droite, « Non calculable : aucun jour-présence » écrit au lieu d'un tiret seul.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Total et lignes ventilées ; la note d'attribution explique les écarts de somme par unité.
2. Exports Excel et PDF absents de l'écran (passer par Rapports) (écart E-14) ; médecins par saisie d'identifiants (écart E-21).

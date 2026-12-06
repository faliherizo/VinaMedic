# 23 — Paramètres du laboratoire

| | |
|---|---|
| Exigences | EF-12, EF-22 |
| Route | `/administration/laboratoire` |
| Page React | `frontend/src/laboratoire/ui/page/PageLaboratoire.tsx` |
| Permission (code) | `laboratoire.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/23-laboratoire-1280.svg) |
| Écarts | aucun relevé |

![Paramètres du laboratoire, portable](../svg/23-laboratoire-1280.svg)

## But

Désigner les catalogues qui traduisent les résultats reçus et les analyses suivies par la ligne du temps.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-12 | Ligne du temps de l'usager : antibiotiques (début, fin), cultures préliminaires et finales, FSC, CRP, créatinine, dosages | Les quatre familles de données apparaissent sur un même axe, au jour près | FSC, CRP, créatinine, dosages désignés comme analyses suivies |
| EF-22 | Interfaces GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence | Un connecteur par système, paramétré (pas codé) ; jeu de messages de chaque système accepté | traduction par correspondances du système source |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Superutil., Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Catalogue des types de spécimen, catalogue des organismes, codes d'observation d'organisme (OBX-3), « Modifier les paramètres ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucun » pour un catalogue non désigné. |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Modification des paramètres. |

## Comportement responsive

390 px : définitions empilées. 1280 px : définitions en deux colonnes. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Aide du champ des codes.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

# 19 — Catalogues et correspondances

| | |
|---|---|
| Exigences | EF-02, EF-22 |
| Route | `/administration/catalogues` |
| Page React | `frontend/src/referentiel/ui/page/PageCatalogues.tsx` |
| Permission (code) | `referentiel.lire` ; écriture `referentiel.gerer` |
| Rôle de la maquette | Superutilisateur |
| Maquettes | [portable, 1280 px](../svg/19-catalogues-1280.svg) |
| Écarts | aucun relevé |

![Catalogues et correspondances, portable](../svg/19-catalogues-1280.svg)

## But

Configurer la terminologie de l'établissement : catalogues, valeurs datées et bilingues, correspondances des codes reçus.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-02 | La terminologie de l'établissement est configurable : précautions additionnelles, abréviations des pathogènes et des antibiotiques, noms des surveillances et des secteurs | Un superutilisateur renomme une abréviation ; tous les écrans et rapports l'affichent sans redéploiement | renommer une abréviation (pathogènes, secteurs, priorités…) ; affichée partout sans redéploiement |
| EF-22 | Interfaces GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence | Un connecteur par système, paramétré (pas codé) ; jeu de messages de chaque système accepté | correspondances par système source, paramétrées et non codées |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `referentiel.gerer` : Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouveau catalogue ».
2. Tableau : catalogue (libellé, code), actions « Valeurs », « Correspondances », « Modifier ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucun catalogue n'est configuré pour votre organisation. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Catalogue, valeurs (période de vigueur, retrait), correspondances. |

## Comportement responsive

390 px : catalogues en cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Chaque action nomme le catalogue.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Priorités des alertes, types d'intervention et organismes sont des données du tenant (ADR 0005).

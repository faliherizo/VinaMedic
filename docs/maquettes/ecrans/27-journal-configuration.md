# 27 — Journal de configuration

| | |
|---|---|
| Exigences | EF-34 |
| Route | `/administration/journal` |
| Page React | `frontend/src/audit/ui/page/PageJournal.tsx` |
| Permission (code) | `audit.configuration.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/27-journal-configuration-1280.svg) |
| Écarts | [E-03](../README.md#e-03), [E-19](../README.md#e-19) |

![Journal de configuration, portable](../svg/27-journal-configuration-1280.svg)

## But

Prouver qui a modifié quoi dans la configuration, quand, avec les versions et l'intégrité de la chaîne.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-34 | Journalisation : accès, tentatives, modifications de données, actions administratives ; journaux immuables, accès restreint | Chaîne d'empreintes ; toute altération détectée ; lecture réservée | modifications de données et actions administratives ; chaîne d'empreintes ; altération détectée ; lecture réservée (partiel : les accès et tentatives relèvent de VM-21) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `audit.lire` : Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Intégrité du journal : « Vérifier l'intégrité ».
2. Filtres : famille, acteur, premier et dernier jour.
3. Tableau : rang, moment, modification, objet et version, « Versions ».
4. Export CSV ou JSON.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune modification ne correspond. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « Chaîne altérée à partir de l'entrée n. » |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Versions d'un objet et écarts (champ, nature, avant, après). |

## Comportement responsive

390 px : entrées en cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Résultat de vérification écrit et annoncé.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. L'aide du filtre « Famille » cite « analytique.indicateur », module PCI absent de VinaMedic (écart E-03).

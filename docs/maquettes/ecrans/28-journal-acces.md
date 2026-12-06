# 28 — Journal des accès (cible VM-21)

| | |
|---|---|
| Exigences | EF-34 |
| Route | proposée : `/administration/journal-acces` |
| Page React | aucune (écran cible ; à créer par VM-21) |
| Permission (code) | proposée : `audit.acces.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/28-journal-acces-1280.svg) |
| Écarts | [E-19](../README.md#e-19) |

![Journal des accès (cible VM-21), portable](../svg/28-journal-acces-1280.svg)

## But

Consulter les accès et les tentatives (connexions réussies et refusées, consultations, démasquages, exports, actions administratives), chaînés par empreinte, en lecture réservée.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-34 | Journalisation : accès, tentatives, modifications de données, actions administratives ; journaux immuables, accès restreint | Chaîne d'empreintes ; toute altération détectée ; lecture réservée | journalisation des accès et tentatives ; journaux immuables (chaîne d'empreintes) ; toute altération détectée ; lecture réservée |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `audit.lire` : Admin org. seulement ; le superadmin n'y a pas accès (séparation des identités).

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Bandeau « Écran cible » tant que l'écran n'existe pas.
2. Intégrité du journal.
3. Filtres combinés : nature, résultat, acteur, période (portés par l'URL).
4. Tableau : rang, moment, nature, acteur, résultat, origine (réseau interne / hors réseau), objet (identifiant interne de l'usager, jamais un NAM).
5. Pagination côté serveur, export CSV.

## États

| État | Présentation |
|---|---|
| Vide | Aucun accès pour ces critères. |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Chaîne altérée à partir de l'entrée n. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Détail d'une entrée (empreinte, empreinte précédente). |

## Comportement responsive

390 px : entrées en cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Résultat écrit (« Réussie », « Refusée ») ; aucune valeur d'identifiant affichée.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- À la création (VM-21) : entrée dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Écran absent de l'application (écart E-19, VM-21).
2. Filtres combinés portés par l'URL.
3. Les consultations sensibles déjà journalisées (preuves de vérification) y apparaissent avec les connexions.
